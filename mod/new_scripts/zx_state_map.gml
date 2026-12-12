/// zx_state_map(map, encoded text)
// ZX: replaces the contents of a map with a copy saved by json_encode().

if(!is_string(argument1)) return false;

var _m = json_decode(argument1);
if (_m==-1) return false;

ds_map_copy(argument0, _m);
ds_map_destroy(_m);
return true;
