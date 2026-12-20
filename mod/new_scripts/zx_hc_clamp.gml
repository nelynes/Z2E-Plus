/// zx_hc_clamp(setting index, value)
// ZX: Hardcore mode. The nearest value of a locked setting that is not easier
// than the normal game. Only for the settings of zx_hc_locked().

switch(argument0){
case 0: return max(argument1,1); // damage taken: normal or double
case 1: return max(argument1,1); // enemy health: normal or double
case 2: return 2;                // magic cost: normal
case 3: return max(argument1,1); // invincibility after a hit: normal or half
case 4: return min(argument1,1); // xp kept on game over: none or 25%
}

return 0; // 3 lives, normal knockback, no rescue, normal xp drain, normal dark rooms, no Redux rules
