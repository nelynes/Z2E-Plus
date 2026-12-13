/// zx_calc_width(setting)
// ZX: DISPLAY > PICTURE WIDTH. Returns the picture width in pixels for a setting:
// 0 auto, 1 16:9, 2 4:3, 3 8:7, 4 1:1.
// 480 is the widescreen width the game was made for, 256 the original NES width.
// 288 is the narrowest the menus fit in.

switch(argument0){
case 1:{return 480; break;} // 16:9
case 2:{return 360; break;} // 4:3
case 3:{return 312; break;} // 8:7
case 4:{return 288; break;} // 1:1
}

// AUTO: on Android the picture follows the shape of the screen (4:3 -> 360, 1:1 -> 288).
if (os_type==os_android)
{
    var _ZX_DW = max(display_get_width(),display_get_height());
    var _ZX_DH = min(display_get_width(),display_get_height());
    if (_ZX_DH>0) return clamp(round(((270*_ZX_DW)/_ZX_DH)/8)*8, 288, 480);
}

return 480;
