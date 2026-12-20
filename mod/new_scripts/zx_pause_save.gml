/// zx_pause_save()
// ZX: Redux rule, save on the pause screen. Saves the file the way a town's
// save point does, experience included. Where the game continues from does
// not change. A Hardcore file saves by itself, so nothing is done there.

if (g.zx_hc)
{
    g.zx_note = "HARDCORE SAVES BY ITSELF";
}
else
{
    g.zx_fast_save = true; // leave the randomizer's spoiler file for later
    file_save(f.file_num, false);
    g.zx_fast_save = false;
    set_saved_value(f.file_num, STR_XP, clamp(f.xp+f.xpPending-f.xpDrain, 0,XP_MAX));
    
    aud_play_sound(get_audio_theme_track(dk_ItemDrop));
    g.zx_note = "GAME SAVED";
}
g.zx_note_t = 120;
