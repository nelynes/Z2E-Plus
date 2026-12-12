/// zx_devroom_data()
// ZX: creates the secret dev room, Town A scene $76.
// The game reads its scene data from a prebuilt file, so the room is added here, 
// right after that file is loaded. It is the Rauru house (scene $75) with its own 
// exits, and the Rare Candy man in place of the lady.
// (Written out entry by entry: going through the whole scene table at startup is far too slow.)

var _dk;

g.dm_rm[?"_TownA_7610_Door_ID"] = -1;
g.dm_rm[?"_TownA_7610_Exit_Num_Area"] = 183;
g.dm_rm[?"_TownA_7610_Exit_Num_Game"] = 1751;
g.dm_rm[?"_TownA_7610_Exit_Num_Rm"] = 2;
g.dm_rm[?"_TownA_7610_Exit_x"] = 33;
g.dm_rm[?"_TownA_7610_Exit_y"] = -32;
g.dm_rm[?"_TownA_7610_Height"] = 99;
g.dm_rm[?"_TownA_7610_Num"] = 16;
g.dm_rm[?"_TownA_7610_Open"] = 1;
g.dm_rm[?"_TownA_7610_Page"] = 0;
g.dm_rm[?"_TownA_7610_Page_x"] = 0;
g.dm_rm[?"_TownA_7610_Page_y"] = 0;
g.dm_rm[?"_TownA_7610_Palette_Idx"] = 16;
g.dm_rm[?"_TownA_7610_Spawn_x"] = 28;
g.dm_rm[?"_TownA_7610_Spawn_y"] = 23;
g.dm_rm[?"_TownA_7610_Type"] = 0;
g.dm_rm[?"_TownA_7610_Width"] = 2;
g.dm_rm[?"_TownA_7610_goto_reen"] = "_TownA_7520";
g.dm_rm[?"_TownA_7620_Door_ID"] = -1;
g.dm_rm[?"_TownA_7620_Exit_Num_Area"] = 182;
g.dm_rm[?"_TownA_7620_Exit_Num_Game"] = 1750;
g.dm_rm[?"_TownA_7620_Exit_Num_Rm"] = 1;
g.dm_rm[?"_TownA_7620_Exit_x"] = -2;
g.dm_rm[?"_TownA_7620_Exit_y"] = -32;
g.dm_rm[?"_TownA_7620_Height"] = 99;
g.dm_rm[?"_TownA_7620_Num"] = 32;
g.dm_rm[?"_TownA_7620_Open"] = 1;
g.dm_rm[?"_TownA_7620_Page"] = 0;
g.dm_rm[?"_TownA_7620_Page_x"] = 0;
g.dm_rm[?"_TownA_7620_Page_y"] = 0;
g.dm_rm[?"_TownA_7620_Palette_Idx"] = 16;
g.dm_rm[?"_TownA_7620_Spawn_x"] = 2;
g.dm_rm[?"_TownA_7620_Spawn_y"] = 23;
g.dm_rm[?"_TownA_7620_Type"] = 0;
g.dm_rm[?"_TownA_7620_Width"] = 2;
g.dm_rm[?"_TownA_7620_goto_reen"] = "_TownA_7520";
g.dm_rm[?"_TownA_76_BackgroundColor"] = 65793;
g.dm_rm[?"_TownA_76_Exit01_Name"] = "_TownA_7620";
g.dm_rm[?"_TownA_76_Exit02_Name"] = "_TownA_7610";
g.dm_rm[?"_TownA_76_Exit_Count"] = 2;
g.dm_rm[?"_TownA_76_FileName_Quest01"] = "TownA_088";
g.dm_rm[?"_TownA_76_Map_Area_Name"] = "RAURU";
g.dm_rm[?"_TownA_76_Music"] = "_House01";
g.dm_rm[?"_TownA_76_NIAO0_Data01"] = 80;
g.dm_rm[?"_TownA_76_NIAO0_Data02"] = 176;
g.dm_rm[?"_TownA_76_NIAO0_Data03"] = 163;
g.dm_rm[?"_TownA_76_NIAO0_init"] = Skull1_init;
g.dm_rm[?"_TownA_76_NIAO0_pal_idx"] = 20;
g.dm_rm[?"_TownA_76_NIAO0_version"] = 1;
g.dm_rm[?"_TownA_76_NIAO0_xy"] = 0;
g.dm_rm[?"_TownA_76_OWRC"] = 23894;
g.dm_rm[?"_TownA_76_Rm_Num_Area"] = 72;
g.dm_rm[?"_TownA_76_Rm_Num_Game"] = 770;
g.dm_rm[?"_TownA_76_Town_House"] = 1;
g.dm_rm[?"_TownA_76_Town_Name"] = "_Rauru";
g.dm_rm[?"_TownA_76_Town_Num"] = 1;
g.dm_rm[?"_TownA_76_View_Data"] = 1;
g.dm_rm[?"_TownA_76_ow_axis"] = 0;
g.dm_rm[?"_TownA_76_show_ow_pos"] = 1;

// The Rare Candy man: NPC_D version 3
_dk = "_TownA_76_PRIO00";
g.dm_spawn[?"_TownA_76_PRIO_Count"]      = 1;
g.dm_spawn[?_dk+"_Obj_Name"]             = object_get_name(NPC_D);
g.dm_spawn[?_dk+"_obj_idx"]              = NPC_D;
g.dm_spawn[?_dk+"_Version"]              = 3;
g.dm_spawn[?_dk+"_OBJVER"]               = object_get_name(NPC_D)+"03";
g.dm_spawn[?_dk+"_x"]                    = 160;
g.dm_spawn[?_dk+"_y"]                    = 184;
g.dm_spawn[?_dk+"_pal_idx"]              = 21;
g.dm_spawn[?_dk+"_Rm_Name"]              = "_TownA_76";
g.dm_spawn[?_dk+"_Spawn_Permission"]     = 1;
g.dm_spawn[?_dk+"_Strong_Encounter"]     = 0;
g.dm_spawn[?_dk+"_Dialogue_Datakey"]     = "0D_02_";
g.dm_spawn[?_dk+"_Sprite_Datakey"]       = STR_Bill;

ds_map_copy(g.dm_spawn_DEFAULT, g.dm_spawn);
