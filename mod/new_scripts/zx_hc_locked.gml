/// zx_hc_locked(setting index)
// ZX: Hardcore mode. True for the settings that a Hardcore file holds at
// their normal value or harder. See zx_hc_clamp().

switch(argument0){
case  0: // damage taken
case  1: // enemy health
case  2: // magic cost
case  3: // invincibility after a hit
case  4: // xp kept on game over
case  5: // lives
case  7: // knockback
case 13: // lava and water rescue
case 15: // xp drain
case 16: // dark rooms
case 17: // Redux rule: item drops
case 18: // Redux rule: Bubbles
case 19: // Redux rule: sword beam
case 20: // Redux rule: Fairy
case 21: // Redux rule: enemy XP
case 22: // Redux rule: crystal XP
case 23: // Redux rule: spell stays ready
case 24: // Redux rule: save on the pause screen
case 25: // Redux rule: continue on the same screen
return true;
}

return false;
