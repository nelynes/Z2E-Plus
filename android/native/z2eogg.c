// Ogg Vorbis encoder for ZOgg.java. Writes one track to a file, fed with 16-bit PCM in pieces.
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <vorbis/vorbisenc.h>

typedef struct {
    FILE *f;
    int channels, ok;
    vorbis_info vi;
    vorbis_comment vc;
    vorbis_dsp_state vd;
    vorbis_block vb;
    ogg_stream_state os;
} Enc;

static void put_page(Enc *e, const ogg_page *og) {
    if (fwrite(og->header, 1, og->header_len, e->f) != (size_t) og->header_len) e->ok = 0;
    if (fwrite(og->body, 1, og->body_len, e->f) != (size_t) og->body_len) e->ok = 0;
}

// Encodes everything that is waiting.
static void drain(Enc *e) {
    ogg_packet op;
    ogg_page og;
    while (vorbis_analysis_blockout(&e->vd, &e->vb) == 1) {
        if (vorbis_analysis(&e->vb, NULL) != 0 || vorbis_bitrate_addblock(&e->vb) != 0) { e->ok = 0; return; }
        while (vorbis_bitrate_flushpacket(&e->vd, &op)) {
            ogg_stream_packetin(&e->os, &op);
            while (ogg_stream_pageout(&e->os, &og)) put_page(e, &og);
        }
    }
}

JNIEXPORT jlong JNICALL Java_com_personal_zalia_ZOgg_open(JNIEnv *env, jclass cls, jstring path, jint channels, jint rate, jfloat quality) {
    Enc *e = calloc(1, sizeof(Enc));
    if (!e) return 0;
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    if (p) {
        e->f = fopen(p, "wb");
        (*env)->ReleaseStringUTFChars(env, path, p);
    }
    if (!e->f) { free(e); return 0; }
    e->channels = channels;
    e->ok = 1;
    vorbis_info_init(&e->vi);
    if (vorbis_encode_init_vbr(&e->vi, channels, rate, quality) != 0) {
        vorbis_info_clear(&e->vi);
        fclose(e->f);
        free(e);
        return 0;
    }
    vorbis_comment_init(&e->vc);
    vorbis_analysis_init(&e->vd, &e->vi);
    vorbis_block_init(&e->vd, &e->vb);
    ogg_stream_init(&e->os, 1);

    ogg_packet a, b, c;
    ogg_page og;
    vorbis_analysis_headerout(&e->vd, &e->vc, &a, &b, &c);
    ogg_stream_packetin(&e->os, &a);
    ogg_stream_packetin(&e->os, &b);
    ogg_stream_packetin(&e->os, &c);
    while (ogg_stream_flush(&e->os, &og)) put_page(e, &og); // the sound itself starts on a new page
    return (jlong) (intptr_t) e;
}

JNIEXPORT jboolean JNICALL Java_com_personal_zalia_ZOgg_write(JNIEnv *env, jclass cls, jlong h, jbyteArray pcm, jint bytes) {
    Enc *e = (Enc *) (intptr_t) h;
    int frames = bytes / (2 * e->channels);
    if (frames <= 0) return e->ok != 0; // telling vorbis "0 samples" would end the track
    jbyte *s = (*env)->GetByteArrayElements(env, pcm, NULL);
    if (!s) return JNI_FALSE;
    const unsigned char *u = (const unsigned char *) s;
    float **buf = vorbis_analysis_buffer(&e->vd, frames);
    for (int i = 0; i < frames; i++)
        for (int c = 0; c < e->channels; c++, u += 2)
            buf[c][i] = (short) (u[0] | (u[1] << 8)) / 32768.f;
    (*env)->ReleaseByteArrayElements(env, pcm, s, JNI_ABORT);
    vorbis_analysis_wrote(&e->vd, frames);
    drain(e);
    return e->ok != 0;
}

JNIEXPORT jboolean JNICALL Java_com_personal_zalia_ZOgg_close(JNIEnv *env, jclass cls, jlong h) {
    Enc *e = (Enc *) (intptr_t) h;
    ogg_page og;
    vorbis_analysis_wrote(&e->vd, 0); // end of the track
    drain(e);
    while (ogg_stream_flush(&e->os, &og)) put_page(e, &og);
    if (fclose(e->f) != 0) e->ok = 0;
    int ok = e->ok;
    ogg_stream_clear(&e->os);
    vorbis_block_clear(&e->vb);
    vorbis_dsp_clear(&e->vd);
    vorbis_comment_clear(&e->vc);
    vorbis_info_clear(&e->vi);
    free(e);
    return ok != 0;
}
