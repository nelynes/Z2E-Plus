/// zx_pf_is(setting index)
// ZX: true for the settings that are kept with each save file: the whole
// Difficulty & Accessibility page. Display and the hotkey belong to the device.

switch(argument0){
case  8: // hotkey
case  9: // picture width
case 10: // screen filter
case 11: // integer scale
return false;
}

return argument0>=0 && argument0<g.ZX_COUNT;
