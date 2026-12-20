/// OptionsMenu_Draw_Zx(YT)
// ZX: Gameplay & Accessibility page, and the Display page


var _YT0 = argument[0];

var _i, _idx, _count;
var _x,_y, _xl,_yt, _yt1;
var _DIST1 = $4; // line spacing
var _dk, _pi, _locked;
var _text, _font, _font_w,_font_h;
var _DK0 = "Zx";


_font   = FONT2;
_font_w = sprite_get_width( _font);
_font_h = sprite_get_height(_font);

_yt1  = _YT0;
_yt1 += _DIST1;


var _COUNT0 = val(dm_options[?_DK0+STR_Count]);
for(_i=0; _i<_COUNT0; _i++)
{
    if (Zx_row_page[_i]!=Zx_page) continue;//_i
    
    _idx = Zx_row_idx[_i];
    if (_idx==-1 && _i && Zx_row_page[_i-1]==Zx_page) _yt1 += $3; // space before a section heading
    if (_idx==-2)       _yt1 += $3; // space before BACK
    
    if (_yt1+_font_h>=MenuWindow_yb)
    {
        break;//_i
    }
    
    _text = val(dm_options[?_DK0+hex_str(_i)+STR_Option+STR_Text], "");
    _locked = false;
    if (_idx==-1)
    {   // section heading
        _xl = Cursor_xl;
        _pi = PI_MENU1;
    }
    else
    {
        _xl = TextArea1_xl;
        if (_i==Zx_cursor) _pi = PI_MENU1;
        else               _pi = PI_MENU2;
        if (g.zx_val[12]!=1 && zx_in_preset(_idx)) _locked = true; // locked by the Z2E STOCK or REDUX preset
        if (g.zx_hc && _idx>=0 && zx_hc_fixed(_idx)) _locked = true; // fixed on a Hardcore file
    }
    if (_locked)
    {   // dark gray: the game's gray text, darkened
        pal_swap_set(global.palette_image, PI_DARK1);
        draw_text_(_xl,_yt1, _text, _font, -1, make_colour_rgb($70,$70,$70));
        pal_swap_reset();
    }
    else draw_text_(_xl,_yt1, _text, _font, _pi);
    
    
    if (_idx>=0)
    {
        _text = val(dm_options[?_DK0+hex_str(_i)+STR_State+hex_str(g.zx_val[_idx])+STR_Text], "");
        if (string_length(_text))
        {
            _xl  = TextArea2_xr;
            _xl -= string_length(_text) * _font_w;
            if (_locked)
            {
                pal_swap_set(global.palette_image, PI_DARK1);
                draw_text_(_xl,_yt1, _text, _font, -1, make_colour_rgb($70,$70,$70));
                pal_swap_reset();
            }
            else draw_text_(_xl,_yt1, _text, _font, _pi);
        }
    }
    
    
    if (_i==Zx_cursor)
    {
        _x = Cursor_xl + (Cursor_W>>1);
        _y = _yt1 + (_font_h>>1); // text yc
        draw_sprite_(Cursor_SPRITE,0, _x,_y, PI_MENU1);
    }
    
    
    _yt1 += _font_h; // text yb
    _yt1 += _DIST1;  // line spacing
}




// OPTION INFO -----------------------------------------------------------
_yt1 = Info_yt;
if (_yt1+Info_FONT_H<MenuWindow_yb)
{
    _dk = _DK0+hex_str(Zx_cursor)+STR_Description;
    _count = val(dm_options[?_dk+STR_Count]);
    if (_count)
    {
        _xl = TextArea1_xl;
        _yt = _yt1;
        pal_swap_set(global.palette_image, PI_MENU1);
        for(_i=0; _i<_count; _i++)
        {
            if (_yt1+Info_FONT_H>=MenuWindow_yb)
            {
                break;//_i
            }
            
            _text = val(dm_options[?_dk+hex_str(_i)]);
            if(!is_string(_text))
            {
                break;//_i
            }
            
            _yt = _yt1;
            _yt1  = draw_text_plus(_xl,Info_xr, _yt, _text, Info_FONT);
            _yt1 += Info_PAD1; // line spacing
        }
        pal_swap_reset();
    }
}
