/// zx_hc_write(mode)
// ZX: Hardcore mode. Writes the small file that tells a Hardcore save file
// where and how to come back: scene, lives, health, magic, experience, skin.
// mode 0: everything as it is now. Only together with file_save(), so what
//         was gained and what the world looks like stay in step.
// mode 1: between saves. Lives, health and magic only ever go down here.
// mode 2: a death that is about to be counted: one life less, full health.

var _lives = lives;
var _hp    = f.hp;
var _mp    = f.mp;

switch(argument0)
{
    case 0:{
    g.zx_hc_xp = clamp(f.xp+f.xpPending-f.xpDrain, 0,XP_MAX);
    break;}

    case 1:{
    _lives = min(_lives, g.zx_hc_lives);
    if (g.zx_hc_hp>=0) _hp = min(_hp, g.zx_hc_hp);
    else               _hp = -1;
    if (g.zx_hc_mp>=0) _mp = min(_mp, g.zx_hc_mp);
    else               _mp = -1;
    break;}

    case 2:{
    _lives = lives-1;
    _hp    = -1; // -1: full
    _mp    = -1;
    break;}
}

var _dm = ds_map_create();
_dm[?"reen"]  = g.zx_hc_reen;
_dm[?"lives"] = _lives;
_dm[?"hp"]    = _hp;
_dm[?"mp"]    = _mp;
_dm[?"xp"]    = g.zx_hc_xp;
_dm[?"skin"]  = val(global.pc.dm_skins[?STR_Current+STR_Idx]);

var _FILE = file_text_open_write("ZALiA_zx_hc_"+string(f.file_num)+".txt");
if (_FILE!=-1)
{
    file_text_write_string(_FILE, json_encode(_dm));
    file_text_close(_FILE);
}
ds_map_destroy(_dm); _dm=undefined;

g.zx_hc_lives = _lives;
g.zx_hc_hp    = _hp;
g.zx_hc_mp    = _mp;
g.zx_hc_t     = 0;
