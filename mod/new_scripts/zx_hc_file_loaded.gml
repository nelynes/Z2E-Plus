/// zx_hc_file_loaded(file num)
// ZX: Hardcore mode. Called from FileSelect_Main_update() right after a
// file was loaded to be played. For a Hardcore file: locks the settings and
// brings back where it was, with the lives, health, magic and experience.

var _FILE_NUM = argument0;

zx_hc_leave();          // in case the last file was a Hardcore one
zx_pf_enter(_FILE_NUM); // every file has its own settings

if(!get_saved_value(_FILE_NUM, "_ZxHardcore", 0)) exit; // !!!!!!!!!!!!!!!!!!


zx_hc_enter();

// The Hall of Fame shows up on the file select screen from the first Hardcore run on
if(!zx_hof_load())
{
    g.zx_hof[?"started"] = 1;
    zx_hof_store();
}


var _FILE_NAME = "ZALiA_zx_hc_"+string(_FILE_NUM)+".txt";
if(!file_exists(_FILE_NAME)) exit; // a new file: the usual start !!!!!!!!!!!

var _FILE = file_text_open_read(_FILE_NAME);
if (_FILE==-1) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
var _DATA = file_text_read_string(_FILE);
            file_text_close(_FILE);

var _dm = json_decode(_DATA);
if (_dm==-1) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

var _val;

_val = _dm[?"reen"];
if (is_string(_val)
&&  string_length(_val) )
{
    f.reen_new_run = _val;
    g.zx_hc_reen   = _val;
}

_val = _dm[?"lives"]; if (is_real(_val)) g.zx_hc_p_lives = _val;
_val = _dm[?"hp"];    if (is_real(_val)) g.zx_hc_p_hp    = _val;
_val = _dm[?"mp"];    if (is_real(_val)) g.zx_hc_p_mp    = _val;
_val = _dm[?"xp"];    if (is_real(_val)){f.xp = clamp(_val, 0,XP_MAX); g.zx_hc_xp = f.xp;}

ds_map_destroy(_dm); _dm=undefined;
