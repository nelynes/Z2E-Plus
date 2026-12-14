/// zx_hof_add_file(file num)
// ZX: Hardcore Hall of Fame. Called from FileSelect_Eliminate_update() just
// before a save file is erased. A Hardcore file that had its game over goes
// to the Hall. The files Hardcore mode kept next to the save file are removed.

var _FILE_NUM = clamp(argument0, 1,SAVE_FILE_MAX);
var _IDX      = _FILE_NUM-1;

if (zx_hc_flag[_IDX]
&&  zx_hc_dead[_IDX] )
{
    zx_hof_add(f.dl_save_names[|_IDX],
               zx_hc_vital(_FILE_NUM, "skin", 0),
               bitCount(dg_stats[#_IDX,6]),
               dg_stats[#_IDX,3],
               dg_stats[#_IDX,4],
               dg_stats[#_IDX,5],
               get_saved_value(_FILE_NUM, STR_Game+STR_Complete+STR_Count, 0));
}

var _OLD_FILE = "ZALiA_zx_hc_"+string(_FILE_NUM)+".txt";
if (file_exists(_OLD_FILE)) file_delete(_OLD_FILE);
_OLD_FILE = "ZALiA_zx_set_"+string(_FILE_NUM)+".txt"; // its settings
if (file_exists(_OLD_FILE)) file_delete(_OLD_FILE);

if (zx_hc_flag[_IDX])
{
    _OLD_FILE = "ZALiA_zx_state_"+string(_FILE_NUM)+".txt";
    if (file_exists(_OLD_FILE)) file_delete(_OLD_FILE);
}

zx_hc_flag[_IDX] = 0;
zx_hc_dead[_IDX] = 0;
