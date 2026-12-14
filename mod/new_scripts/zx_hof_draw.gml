/// zx_hof_draw()
// ZX: Hardcore Hall of Fame. Drawn over the file select screen, from
// zx_hc_fs_draw(). Two columns of 5 runs: place, Link in the skin of the run,
// the name, the three levels, and the crystals placed in palaces.

var _i,_j, _x,_y, _text, _skin, _datakey;
var _XC = viewXC();
var _YT = viewYT();
var _COUNT = clamp(val(g.zx_hof[?"n"]), 0,10);

draw_sprite_(spr_1x1_WHT,0, viewXL(),_YT, -1, viewW(),viewH(), p.C_BLK1);

_text = "HARDCORE HALL OF FAME";
draw_text_(_XC-((string_length(_text)<<3)>>1), _YT+$10, _text, -1, global.PI_MOB_RED);

if(!_COUNT)
{
    _text = "NO RUN HAS ENDED YET";
    draw_text_(_XC-((string_length(_text)<<3)>>1), viewYC()-$10, _text, -1, PI_MENU1);
    _text = "ELIMINATE A FALLEN FILE";
    draw_text_(_XC-((string_length(_text)<<3)>>1), viewYC()+$04, _text, -1, PI_DARK0);
    _text = "TO BRING IT HERE";
    draw_text_(_XC-((string_length(_text)<<3)>>1), viewYC()+$10, _text, -1, PI_DARK0);
}


var _CELL_H = $24;
var _YT1    = _YT+$28;
var _SKIN_COUNT = val(global.pc.dm_skins[?STR_Set+STR_Count], 1);
var _SKIN_IDX   = val(global.pc.dm_skins[?STR_Current+STR_Idx]);
var _SKIN_IMAGE = global.pc.Skin_image;

for(_i=0; _i<_COUNT; _i++)
{
    if (_i<5) _x = _XC-$84;
    else      _x = _XC+$02;
    _y = _YT1 + (_CELL_H*(_i mod 5));

    // place
    draw_text_(_x,_y+$0D, string(_i+1), -1, PI_MENU1);

    // Link, in the skin and colors of this run
    _skin = clamp(val(g.zx_hof[?"skin"+string(_i)]), 0,max(0,_SKIN_COUNT-1));
    with(global.pc)
    {
        _datakey   = val(dm_skins[?hex_str(_skin)+STR_Datakey], STR_undefined);
        dm_skins[?STR_Current+STR_Idx] = _skin;
        Skin_image = val(dm_skins[?_datakey+STR_Sprite], PCSkin_DEFAULT_SPRITE);
    }
    if (g.zx_hof_pal!=-1) pal_swap_set(g.zx_hof_pal, _i+1);
    draw_pc_skin(_x+$1C,_y+$12, 1,1, global.pc.behavior_IDLE, false, 1,1, 0);
    pal_swap_reset();

    // name
    _text = string(val(g.zx_hof[?"name"+string(_i)], "-"));
    if (val(g.zx_hof[?"done"+string(_i)])) _text += " Q"+string(val(g.zx_hof[?"done"+string(_i)])+1); // it finished the game
    draw_text_(_x+$2A,_y+$02, _text, -1, PI_MENU1);

    // levels: attack, magic, life
    for(_j=0; _j<3; _j++)
    {
        switch(_j){
        case 0:{_text = string(val(g.zx_hof[?"atk"+string(_i)])); break;}
        case 1:{_text = string(val(g.zx_hof[?"mag"+string(_i)])); break;}
        case 2:{_text = string(val(g.zx_hof[?"lif"+string(_i)])); break;}
        }
        draw_sprite_(dl_spr_statIcon[|_j],0, _x+$2A+(_j*$16)+4,_y+$0D+4, PI_MENU1);
        draw_text_(_x+$2A+(_j*$16)+$0A,_y+$0D, _text, -1, PI_MENU1);
    }

    // crystals placed in palaces
    _text = string(val(g.zx_hof[?"cry"+string(_i)]))+" CRYSTALS";
    if (val(g.zx_hof[?"cry"+string(_i)])==1) _text = "1 CRYSTAL";
    draw_text_(_x+$2A,_y+$18, _text, -1, PI_DARK0);
}

// the skin in use comes back
with(global.pc)
{
    dm_skins[?STR_Current+STR_Idx] = _SKIN_IDX;
    Skin_image = _SKIN_IMAGE;
}


_text = "PRESS START";
draw_text_(_XC-((string_length(_text)<<3)>>1), viewYB()-$14, _text, -1, PI_DARK0);
