/// zx_hotkey_name()
// ZX: name of the hotkey button setting, for the controls menu

switch(g.zx_val[8]){
case 0:{return "MAGIC BUTTON"; break;}
case 1:{return "L2"; break;}
case 2:{return "R2"; break;}
case 3:{return "L3"; break;}
case 4:{return "R3"; break;}
}

return "OFF";
