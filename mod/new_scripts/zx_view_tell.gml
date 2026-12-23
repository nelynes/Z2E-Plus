/// zx_view_tell()
// ZX: tells the Android app where the game picture is on the screen, and if the screen
// filters are switched off with the hotkey. The app's own filters (side panel, ZFilter.java)
// need both. Called every step by Surface, writes the file only when something changed.
// The line: filters on, x, y, width, height, window width, window height


if (os_type!=os_android) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

var _WW = window_get_width();
var _WH = window_get_height();
if (_WW<=0 || _WH<=0)
{
    _WW = display_get_width();
    _WH = display_get_height();
}
var _SW = surface_get_width( application_surface);
var _SH = surface_get_height(application_surface);
if (_SW<=0 || _SH<=0) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

// the same placement as in Surface_Post_Draw()
var _S = min(_WW/_SW, _WH/_SH);
if (zx_filter && zx_integer) _S = max(1, floor(_S));
var _DW = round(_SW*_S);
var _DH = round(_SH*_S);

var _ON = 1;
if (g.zx_shaders_off) _ON = 0;

var _LINE = string(_ON)
    +" "+string((_WW-_DW) div 2)+" "+string((_WH-_DH) div 2)
    +" "+string(_DW)+" "+string(_DH)
    +" "+string(_WW)+" "+string(_WH);
if (_LINE==zx_view_told) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

var _FILE = file_text_open_write("ZALiA_view.txt");
if (_FILE==-1) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
file_text_write_string(_FILE, _LINE);
file_text_close(_FILE);
zx_view_told = _LINE;
