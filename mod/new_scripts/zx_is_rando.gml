/// zx_is_rando()
// ZX: true if the loaded save file has any randomizer setting switched on.

var _dm = global.dm_save_file_settings;
if(!ds_exists(_dm, ds_type_map)) return false;

var _R = STR_Randomize;
if (val(_dm[?_R+STR_Item+STR_Locations]))    return true;
if (val(_dm[?_R+STR_Spell+STR_Locations]))   return true;
if (val(_dm[?_R+STR_Spell+STR_Cost]))        return true;
if (val(_dm[?_R+STR_Key+STR_Locations]))     return true;
if (val(_dm[?_R+STR_PBAG+STR_Locations]))    return true;
if (val(_dm[?_R+STR_Skill+STR_Locations]))   return true;
if (val(_dm[?_R+STR_Town+STR_Locations]))    return true;
if (val(_dm[?_R+STR_Kakusu+STR_Locations]))  return true;
if (val(_dm[?_R+STR_Dungeon+STR_Locations])) return true;
if (val(_dm[?_R+STR_Dungeon+STR_Boss]))      return true;
if (val(_dm[?_R+STR_Dungeon+STR_Room]))      return true;
if (val(_dm[?_R+STR_Dungeon+STR_Tileset]))   return true;
if (val(_dm[?_R+STR_Enemy+STR_HP]))          return true;
if (val(_dm[?_R+STR_Enemy+STR_Damage]))      return true;
if (val(_dm[?_R+STR_Enemy+STR_ENIGMA]))      return true;
if (val(_dm[?_R+STR_Enemy+STR_Spawner]))     return true;
if (val(_dm[?_R+STR_Level+STR_Cost]))        return true;
if (val(_dm[?_R+STR_XP]))                    return true;
return false;
