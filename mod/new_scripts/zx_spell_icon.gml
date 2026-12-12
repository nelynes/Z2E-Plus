/// zx_spell_icon(spell bit)
// ZX: sub image of spr_zx_spell_icons for a spell

switch(argument0){
case SPL_PRTC:{return 0; break;}
case SPL_JUMP:{return 1; break;}
case SPL_LIFE:{return 2; break;}
case SPL_FARY:{if (g.CuccoSpell2_Acquired && g.CuccoSpell2_Option) return 9; // shows as CUCCO
               return 3; break;}
case SPL_FIRE:{return 4; break;}
case SPL_RFLC:{return 5; break;}
case SPL_SPEL:{return 6; break;}
case SPL_THUN:{return 7; break;}
case SPL_SUMM:{return 8; break;}
}

return 0;
