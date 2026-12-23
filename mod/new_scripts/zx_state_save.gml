/// zx_state_save()
// ZX save state. Remembers where Link is and everything he has: the scene and the 
// spot he stands on, life, magic, lives, XP, levels, spells, items, keys, crystals, 
// quest progress, opened locks and collected pickups.
// One slot for each save file, kept in its own file so it survives closing the game.
// It does not touch the game's own save file.
// Not kept: enemies and other moving things in the scene. They start over on load.

if(!zx_can_warp())      return false;
if(!is_string(f.reen))  return false;

var _m = ds_map_create();
_m[?"ver"]  = 2;
_m[?"reen"] = f.reen;
_m[?"rm"]   = g.rm_name;
_m[?"x"]    = global.pc.x;
_m[?"y"]    = global.pc.y;
_m[?"cucco2"] = g.CuccoSpell2_Acquired;
_m[?"cucco_on"] = g.CuccoSpell2_Active; // Cucco form, see zx_state_load()
_m[?"qs"]     = g.zx_qs;
_m[?"lives"] = lives;
_m[?"xp"] = f.xp;
_m[?"xpNext"] = f.xpNext;
_m[?"hp"] = f.hp;
_m[?"mp"] = f.mp;
_m[?"level_atk"] = f.level_atk;
_m[?"level_mag"] = f.level_mag;
_m[?"level_lif"] = f.level_lif;
_m[?"cont_pieces_hp"] = f.cont_pieces_hp;
_m[?"cont_pieces_mp"] = f.cont_pieces_mp;
_m[?"spells"] = f.spells;
_m[?"items"] = f.items;
_m[?"skills"] = f.skills;
_m[?"Cucco_skills"] = f.Cucco_skills;
_m[?"crystals"] = f.crystals;
_m[?"kakusu_count"] = f.kakusu_count;
_m[?"key_count"] = f.key_count;
_m[?"dm_kakusu"] = json_encode(f.dm_kakusu);
_m[?"dm_keys"] = json_encode(f.dm_keys);
_m[?"dm_openedLocks"] = json_encode(f.dm_openedLocks);
_m[?"dm_jars"] = json_encode(f.dm_jars);
_m[?"dm_PBags"] = json_encode(f.dm_PBags);
_m[?"dm_1up_doll"] = json_encode(f.dm_1up_doll);
_m[?"dm_explored"] = json_encode(f.dm_explored);
_m[?"dm_quests"] = json_encode(f.dm_quests);
_m[?"dm_challenges"] = json_encode(f.dm_challenges);

var _FILE = file_text_open_write("ZALiA_zx_state_"+string(f.file_num)+".txt");
if (_FILE!=-1)
{
    file_text_write_string(_FILE, json_encode(_m));
    file_text_close(_FILE);
}
ds_map_destroy(_m);

aud_play_sound(get_audio_theme_track(STR_Sword+STR_Beam));
return true;
