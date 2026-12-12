/// zx_apply()
// ZX: applies Difficulty & Accessibility settings that are stored in other variables.

with(g)
{
    switch(zx_val[4]){ // XP kept on game over
    default:{mod_Gameover_XP_PENALTY = 0.25; break;}
    case 0: {mod_Gameover_XP_PENALTY = 0;    break;}
    case 2: {mod_Gameover_XP_PENALTY = 0.50; break;}
    case 3: {mod_Gameover_XP_PENALTY = 1;    break;}
    }
    
    switch(zx_val[5]){ // lives after continue
    default:{STARTING_LIVES = 3; break;}
    case 1: {STARTING_LIVES = 5; break;}
    case 2: {STARTING_LIVES = 9; break;}
    }
}
