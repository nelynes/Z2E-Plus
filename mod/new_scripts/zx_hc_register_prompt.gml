/// zx_hc_register_prompt()
// ZX: Hardcore mode. Runs instead of FileSelect_Register_update() while the
// game mode question is open. It opens when DONE is chosen for a new file.
// zx_hc_prompt 1: NORMAL or HARDCORE.  2: the Hardcore warning, to be confirmed.
// The file is created here, when the question is answered.

var _i;
var _DIR = 0;
     if (input_down_pressed || input_select_pressed) _DIR =  1;
else if (input_up_pressed)                           _DIR = -1;

if (_DIR!=0)
{
    zx_hc_cursor = (zx_hc_cursor+_DIR+2) mod 2;
    aud_play_sound(get_audio_theme_track(CURSOR_SOUND_THEME2));
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


if (input_b_pressed)
{   // back
    if (zx_hc_prompt==2) zx_hc_prompt = 1;
    else                 zx_hc_prompt = 0;
    zx_hc_cursor = 0;
    aud_play_sound(get_audio_theme_track(BACK_SOUND_THEME1));
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


if(!input_a_pressed
&& !input_start_pressed )
{
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


var _HARDCORE = false;
if (zx_hc_prompt==1)
{
    if (zx_hc_cursor==1)
    {   // HARDCORE: show the warning first
        zx_hc_prompt = 2;
        zx_hc_cursor = 0;
        aud_play_sound(get_audio_theme_track(CONFIRM_SOUND_THEME1));
        exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
    }
}
else
{
    if (zx_hc_cursor==0)
    {   // GO BACK
        zx_hc_prompt = 1;
        zx_hc_cursor = 0;
        aud_play_sound(get_audio_theme_track(BACK_SOUND_THEME1));
        exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
    }

    _HARDCORE = true;
}


// ------------------------------------------------------------
// Create the file, as FileSelect_Register_update() does for DONE
var _FILE_NUM = Register_file_num;
if(!get_saved_value(_FILE_NUM,f.SDNAME_saveCreated,0))
{
    var _is_empty = true;
    for(_i=string_length(f.dl_save_names[|_FILE_NUM-1]); _i>=1; _i--)
    {
        if (string_char_at(f.dl_save_names[|_FILE_NUM-1],_i)!=" ")
        {
            _is_empty = false;
            break;//_i
        }
    }

    if (_is_empty) f.dl_save_names[|_FILE_NUM-1] = "-";
    FileSelect_register_file(_FILE_NUM);

    // nothing may be left over from an older file in this slot
    var _OLD_FILE = "ZALiA_zx_hc_"+string(_FILE_NUM)+".txt";
    if (file_exists(_OLD_FILE)) file_delete(_OLD_FILE);
    _OLD_FILE = "ZALiA_zx_set_"+string(_FILE_NUM)+".txt"; // its settings
    if (file_exists(_OLD_FILE)) file_delete(_OLD_FILE);

    if (_HARDCORE)
    {
        set_saved_value(_FILE_NUM, "_ZxHardcore", 1);

        _OLD_FILE = "ZALiA_zx_state_"+string(_FILE_NUM)+".txt";
        if (file_exists(_OLD_FILE)) file_delete(_OLD_FILE);
    }
}

zx_hc_prompt = 0;
zx_hc_cursor = 0;
aud_play_sound(get_audio_theme_track(CONFIRM_SOUND_THEME2));

cue_change_state = CUE_CHANGE_STATE_1B;
cue_cover_start  = CUE_COVER_START_1B;
cue_cover_stop   = CUE_COVER_STOP_1B;

g.counter1 = 0;
state_pending = State_MAIN; // Go to Main
state         = State_NULL;
