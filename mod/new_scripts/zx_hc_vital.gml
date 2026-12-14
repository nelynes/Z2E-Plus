/// zx_hc_vital(file num, key, default)
// ZX: Hardcore mode. One value from the small file that zx_hc_write() keeps
// next to a Hardcore save file: "reen", "lives", "hp", "mp", "xp", "skin".

var _FILE_NAME = "ZALiA_zx_hc_"+string(argument0)+".txt";
if(!file_exists(_FILE_NAME)) return argument2;

var _FILE = file_text_open_read(_FILE_NAME);
if (_FILE==-1) return argument2;
var _DATA = file_text_read_string(_FILE);
            file_text_close(_FILE);

var _dm = json_decode(_DATA);
if (_dm==-1) return argument2;

var _val = _dm[?argument1];
ds_map_destroy(_dm); _dm=undefined;

if (is_undefined(_val)) return argument2;
return _val;
