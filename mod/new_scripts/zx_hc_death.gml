/// zx_hc_death()
// ZX: Hardcore mode. Called once from DeathScreen_Step(), a moment before the
// life is taken. Saves the file. With the last life gone the file is marked
// dead: it stays on the file select screen but can not be played again.

if(!g.zx_hc) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

f.death_count++; // DeathScreen_Step() adds it for real when the screen ends
file_save(f.file_num, false);
f.death_count--;

zx_hc_write(2);

if (lives-1<=0)
{
    set_saved_value(f.file_num, "_ZxDead", 1);

    var _STATE_FILE = "ZALiA_zx_state_"+string(f.file_num)+".txt";
    if (file_exists(_STATE_FILE)) file_delete(_STATE_FILE);
}
