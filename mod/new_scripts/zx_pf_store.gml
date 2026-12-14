/// zx_pf_store()
// ZX: settings per save file. Writes the settings of the file being played
// to a small file next to its save file. Called from save_game_pref().

var _i;

if(!g.zx_pf) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

var _dm = ds_map_create();
for(_i=0; _i<g.ZX_COUNT; _i++)
{
    if(!zx_pf_is(_i)) continue;//_i
    _dm[?"v"+string(_i)] = g.zx_val[_i];
    _dm[?"c"+string(_i)] = g.zx_cust[_i];
}
var _DATA = json_encode(_dm);
ds_map_destroy(_dm); _dm=undefined;

var _FILE = file_text_open_write("ZALiA_zx_set_"+string(g.zx_pf)+".txt");
if (_FILE==-1) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
file_text_write_string(_FILE, _DATA);
file_text_close(_FILE);
