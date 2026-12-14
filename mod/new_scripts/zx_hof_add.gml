/// zx_hof_add(name, skin, crystals, atk, mag, lif, done)
// ZX: Hardcore Hall of Fame. Puts a run in its place and keeps the best 10.
// Ranked by crystals placed in palaces first, then the three levels added up.
// A run that finished the game ranks above the ones that did not.
// Among equal runs the older one stays ahead.

var _NAME  = argument0;
var _SKIN  = argument1;
var _CRY   = argument2;
var _ATK   = argument3;
var _MAG   = argument4;
var _LIF   = argument5;
var _DONE  = argument6;
var _SCORE = (_DONE*1000000) + (_CRY*1000) + _ATK+_MAG+_LIF;
var _MAX   = 10;

var _i, _j, _key;
var _STARTED = zx_hof_load();
var _n = clamp(val(g.zx_hof[?"n"]), 0,_MAX);

var _pos = _n;
for(_i=0; _i<_n; _i++)
{
    if (_SCORE>val(g.zx_hof[?"s"+string(_i)]))
    {
        _pos = _i;
        break;//_i
    }
}

if (_pos>=_MAX) exit; // not among the best 10 !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!


var _dl_KEYS = ds_list_create();
ds_list_add(_dl_KEYS, "name","skin","cry","atk","mag","lif","done","s");
var _KEYS = ds_list_size(_dl_KEYS);

// move the runs below it one place down
for(_i=min(_n,_MAX-1); _i>_pos; _i--)
{
    for(_j=0; _j<_KEYS; _j++)
    {
        _key = _dl_KEYS[|_j];
        g.zx_hof[?_key+string(_i)] = g.zx_hof[?_key+string(_i-1)];
    }
}
ds_list_destroy(_dl_KEYS); _dl_KEYS=undefined;

g.zx_hof[?"name"+string(_pos)] = _NAME;
g.zx_hof[?"skin"+string(_pos)] = _SKIN;
g.zx_hof[?"cry" +string(_pos)] = _CRY;
g.zx_hof[?"atk" +string(_pos)] = _ATK;
g.zx_hof[?"mag" +string(_pos)] = _MAG;
g.zx_hof[?"lif" +string(_pos)] = _LIF;
g.zx_hof[?"done"+string(_pos)] = _DONE;
g.zx_hof[?"s"   +string(_pos)] = _SCORE;

g.zx_hof[?"n"]       = min(_n+1, _MAX);
g.zx_hof[?"started"] = 1;

zx_hof_store();
g.zx_hof_dirty = true;
