/// zx_map_clone_prefix(map, old prefix, new prefix)
// ZX: copies every entry whose key starts with the old prefix to a key that 
// starts with the new prefix. Text values that name the old prefix are renamed too.

var _ZX_MAP = argument0;
var _ZX_OLD = argument1;
var _ZX_NEW = argument2;
var _ZX_LEN = string_length(_ZX_OLD);
var _i, _k, _v;

var _ZX_KEYS = ds_list_create();
_k = ds_map_find_first(_ZX_MAP);
while(!is_undefined(_k))
{
    if (is_string(_k) && string_copy(_k,1,_ZX_LEN)==_ZX_OLD) ds_list_add(_ZX_KEYS,_k);
    _k = ds_map_find_next(_ZX_MAP,_k);
}

for(_i=ds_list_size(_ZX_KEYS)-1; _i>=0; _i--)
{
    _k = _ZX_KEYS[|_i];
    _v = _ZX_MAP[?_k];
    if (is_string(_v)) _v = string_replace_all(_v,_ZX_OLD,_ZX_NEW);
    _ZX_MAP[?_ZX_NEW+string_delete(_k,1,_ZX_LEN)] = _v;
}

var _ZX_COUNT = ds_list_size(_ZX_KEYS);
ds_list_destroy(_ZX_KEYS);
return _ZX_COUNT;
