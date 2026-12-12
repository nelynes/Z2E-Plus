/// zx_devroom_update()
// ZX: the hidden way into the dev room. Called every frame from zx_hotkeys_update().
// In the first house of Rauru, stand in front of the window above the table 
// and hold UP for 3 seconds.

var _ZX_OK = false;
if (zx_can_warp() 
&&  g.rm_name==Area_TownA+"75" 
&&  Up_held 
&& !Left_held && !Right_held && !Down_held 
&&  abs(global.pc.x-$50) <= $10 ) // the window is 16 pixels wide, centred on x $50
{
    _ZX_OK = true;
}

if (_ZX_OK) zx_dev_timer++;
else        zx_dev_timer = 0;

if (zx_dev_timer>=180) // 3 seconds
{
    zx_dev_timer = 0;
    zx_warp(Area_TownA+"76"+hex_str(g.EXIT_DIR_LEFT));
    aud_play_sound(get_audio_theme_track(STR_Sword+STR_Beam));
}
