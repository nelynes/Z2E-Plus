/// zx_hc_fs_draw()
// ZX: Hardcore mode on the file select screen. Called last in FileSelect_Draw().
// - marks Hardcore files, and the ones that had their game over
// - the HALL OF FAME row below the frame, and the Hall itself
// - the game mode question when a file is created, see zx_hc_register_prompt()

var _i, _x,_y, _text, _pi;
var _XC = viewXC();


if (state==State_MAIN)
{
    if (zx_hof_open)
    {
        zx_hof_draw();
        exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
    }

    for(_i=0; _i<SAVE_FILE_MAX; _i++)
    {
        if(!dg_stats[#_i,0]
        || !zx_hc_flag[_i] )
        {
            continue;//_i
        }

        if (zx_hc_dead[_i]) _text = "FALLEN";
        else                _text = "HARDCORE";
        _x = DEATHS_X + ($04<<3);
        _y = DEATHS_Y + (SAVE_FILE_PAD*_i) + 1;
        // a skull, white for a run that is alive and red for one that has ended
        if (zx_hc_dead[_i]) draw_sprite_(spr_Skull_1a_WRB,0, _x+8,_y+7, -1, 1,1, make_colour_rgb($D8,$28,$00));
        else                draw_sprite_(spr_Skull_1a_WRB,0, _x+8,_y+7, -1, 1,1, c_white);
        draw_text_(_x+$14,_y, _text, -1, global.PI_MOB_RED);
    }

    if (zx_hof_unlocked)
    {
        draw_text_(xl+($04<<3), yt+$AC, "HALL OF FAME", -1, PI_MENU1);
    }

    if (Main_cursor<SAVE_FILE_MAX
    &&  zx_hc_dead[Main_cursor] )
    {
        _y = yt+$C0;
        _text = "THIS RUN HAS ENDED.";
        draw_text_(_XC-((string_length(_text)<<3)>>1), _y, _text, -1, PI_MENU1);
        _text = "ELIMINATE THE FILE TO SEND IT";
        draw_text_(_XC-((string_length(_text)<<3)>>1), _y+$0C, _text, -1, PI_MENU1);
        _text = "TO THE HALL OF FAME.";
        draw_text_(_XC-((string_length(_text)<<3)>>1), _y+$18, _text, -1, PI_MENU1);
    }
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


if (state!=State_REGISTER
|| !zx_hc_prompt )
{
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


// ------------------------------------------------------------
// The game mode question
draw_sprite_(spr_1x1_WHT,0, viewXL(),viewYT(), -1, viewW(),viewH(), p.C_BLK1);

var _dl_text = ds_list_create();
var _OPTION0, _OPTION1;
if (zx_hc_prompt==1)
{
    ds_list_add(_dl_text, "CHOOSE A GAME MODE", "");
    if (zx_hc_cursor==0)
    {
        ds_list_add(_dl_text, "THE GAME AS IT IS.");
        ds_list_add(_dl_text, "AFTER A GAME OVER YOU CONTINUE.");
    }
    else
    {
        ds_list_add(_dl_text, "ONE RUN.");
        ds_list_add(_dl_text, "A GAME OVER ENDS THE FILE.");
    }
    _OPTION0 = "NORMAL";
    _OPTION1 = "HARDCORE";
}
else
{
    ds_list_add(_dl_text, "HARDCORE MODE", "");
    ds_list_add(_dl_text, "A GAME OVER ENDS THIS FILE.");
    ds_list_add(_dl_text, "IT CAN NOT BE CONTINUED.");
    ds_list_add(_dl_text, "THE GAME SAVES BY ITSELF.");
    ds_list_add(_dl_text, "NO SAVE STATES.");
    ds_list_add(_dl_text, "NO EASIER SETTINGS.");
    _OPTION0 = "GO BACK";
    _OPTION1 = "START HARDCORE";
}

_y = viewYC()-$50;
for(_i=0; _i<ds_list_size(_dl_text); _i++)
{
    _text = _dl_text[|_i];
    if (_i==0) _pi = global.PI_MOB_RED;
    else       _pi = PI_MENU1;
    if (string_length(_text)) draw_text_(_XC-((string_length(_text)<<3)>>1), _y, _text, -1, _pi);
    _y += $0C;
}
ds_list_destroy(_dl_text); _dl_text=undefined;

_y = viewYC()+$18;
_x = _XC-$30;
for(_i=0; _i<2; _i++)
{
    if (_i) _text = _OPTION1;
    else    _text = _OPTION0;
    if (_i==zx_hc_cursor) _pi = PI_MENU1;
    else                  _pi = PI_DARK0;
    draw_text_(_x,_y+(_i*$10), _text, -1, _pi);
}
draw_sprite_(MenuCursor_sprite,0, _x-$10,_y+(zx_hc_cursor*$10)+5, global.PI_MOB_ORG);
