/// zx_state_load()
// ZX load state: puts everything back the way zx_state_save() remembered it, 
// then takes Link to that scene. zx_state_update() puts him on the remembered spot.

if(!zx_can_warp()) return false;

var _NAME = "ZALiA_zx_state_"+string(f.file_num)+".txt";
var _m = -1;
if (file_exists(_NAME))
{
    var _FILE = file_text_open_read(_NAME);
    var _DATA = file_text_read_string(_FILE);
                file_text_close(_FILE);
    _m = json_decode(_DATA);
}

if (_m==-1 
||  is_undefined(_m[?"reen"]) 
||  is_undefined(g.dm_rm[?_m[?"reen"]+STR_Exit_x]) )
{   // nothing saved yet, or the scene is not known
    if (_m!=-1) ds_map_destroy(_m);
    aud_play_sound(get_audio_theme_track(dk_CursorSpellMenu));
    return false;
}

var _v;
_v = _m[?"lives"]; if (is_real(_v)) lives = _v;
_v = _m[?"xp"]; if (is_real(_v)) f.xp = _v;
_v = _m[?"xpNext"]; if (is_real(_v)) f.xpNext = _v;
_v = _m[?"hp"]; if (is_real(_v)) f.hp = _v;
_v = _m[?"mp"]; if (is_real(_v)) f.mp = _v;
_v = _m[?"level_atk"]; if (is_real(_v)) f.level_atk = _v;
_v = _m[?"level_mag"]; if (is_real(_v)) f.level_mag = _v;
_v = _m[?"level_lif"]; if (is_real(_v)) f.level_lif = _v;
_v = _m[?"cont_pieces_hp"]; if (is_real(_v)) f.cont_pieces_hp = _v;
_v = _m[?"cont_pieces_mp"]; if (is_real(_v)) f.cont_pieces_mp = _v;
_v = _m[?"spells"]; if (is_real(_v)) f.spells = _v;
_v = _m[?"items"]; if (is_real(_v)) f.items = _v;
_v = _m[?"skills"]; if (is_real(_v)) f.skills = _v;
_v = _m[?"Cucco_skills"]; if (is_real(_v)) f.Cucco_skills = _v;
_v = _m[?"crystals"]; if (is_real(_v)) f.crystals = _v;
_v = _m[?"kakusu_count"]; if (is_real(_v)) f.kakusu_count = _v;
_v = _m[?"key_count"]; if (is_real(_v)) f.key_count = _v;
f.hp        = max(1, f.hp);
f.xpPending = 0;
f.xpDrain   = 0;
_v = _m[?"cucco2"]; if (is_real(_v)) g.CuccoSpell2_Acquired = _v;
_v = _m[?"qs"];     if (is_real(_v)) g.zx_qs = _v;
_v = _m[?"cucco_on"]; if (is_real(_v)) g.CuccoSpell2_Active = _v;

// Spells cast after the state was saved end here, the same way they end when Link 
// enters a new scene. Otherwise a spell could be cast, the state loaded for the 
// magic back, and the spell kept. Cucco form is part of the state: it comes back 
// only if Link was a Cucco when the state was saved.
with(g)
{
    ds_list_clear(dl_spell_history);
    ds_list_add(  dl_spell_history,0);
    spell_cast_this_frame = 0;
    spells_active         = 0;
    if (mod_PC_CUCCO_1 
    &&  CuccoSpell2_Acquired 
    &&  CuccoSpell2_Active 
    &&  CuccoSpell2_Option )
    {
        spells_active |= SPL_FARY;
    }
    if ((!mod_CAST_SPELL_CONDITION || zx_val[23]) // as at the start of a scene, see g_Room_Start()
    &&  f.spells & spell_selected )
    {
        spell_ready = spell_selected;
    }
}

zx_state_map(f.dm_kakusu, _m[?"dm_kakusu"]);
zx_state_map(f.dm_keys, _m[?"dm_keys"]);
zx_state_map(f.dm_openedLocks, _m[?"dm_openedLocks"]);
zx_state_map(f.dm_jars, _m[?"dm_jars"]);
zx_state_map(f.dm_PBags, _m[?"dm_PBags"]);
zx_state_map(f.dm_1up_doll, _m[?"dm_1up_doll"]);
zx_state_map(f.dm_explored, _m[?"dm_explored"]);
zx_state_map(f.dm_quests, _m[?"dm_quests"]);
zx_state_map(f.dm_challenges, _m[?"dm_challenges"]);

g.zx_state_pending = true;
g.zx_state_wait    = 0;
g.zx_state_rm      = _m[?"rm"];
g.zx_state_x       = _m[?"x"];
g.zx_state_y       = _m[?"y"];

var _REEN = _m[?"reen"];
ds_map_destroy(_m);

zx_warp(_REEN);
aud_play_sound(get_audio_theme_track(STR_Sword+STR_Beam));
return true;
