/// zx_pf_enter(file num)
// ZX: settings per save file. Called when a file is loaded to be played.
// The settings of the title screen are put aside in zx_pf_val/zx_pf_cust and
// come back in zx_pf_leave(). A file without settings of its own yet starts
// with the ones of the title screen.

var _i, _val;
var _FILE_NUM = argument0;

zx_pf_leave(); // in case another file was being played

with(g)
{
    for(_i=0; _i<ZX_COUNT; _i++)
    {
        zx_pf_val[_i]  = zx_val[_i];
        zx_pf_cust[_i] = zx_cust[_i];
    }
    zx_pf = _FILE_NUM;
}


var _FILE_NAME = "ZALiA_zx_set_"+string(_FILE_NUM)+".txt";
var _dm = -1;
if (file_exists(_FILE_NAME))
{
    var _FILE = file_text_open_read(_FILE_NAME);
    if (_FILE!=-1)
    {
        var _DATA = file_text_read_string(_FILE);
                    file_text_close(_FILE);
        _dm = json_decode(_DATA);
    }
}

if (_dm==-1)
{
    zx_pf_store(); // from here on the file has its own
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}

for(_i=0; _i<g.ZX_COUNT; _i++)
{
    if(!zx_pf_is(_i)) continue;//_i
    _val = _dm[?"v"+string(_i)]; if (is_real(_val)) g.zx_val[_i]  = _val;
    _val = _dm[?"c"+string(_i)]; if (is_real(_val)) g.zx_cust[_i] = _val;
}
ds_map_destroy(_dm); _dm=undefined;
if (g.zx_val[10]>1) g.zx_val[10] = 1; // scanlines, LCD grid and CRT (2 to 4 before 0.5) are in the app now

if (g.zx_val[12]!=1)
{   // a locked preset: its values, also for the settings that were added after the file was last played
    for(_i=0; _i<g.ZX_COUNT; _i++)
    {
        if (zx_in_preset(_i) && zx_pf_is(_i)) g.zx_val[_i] = zx_preset_value(g.zx_val[12], _i);
    }
}

zx_apply();
