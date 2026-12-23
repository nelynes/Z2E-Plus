/// zx_in_preset(setting index)
// ZX: true for the settings that the gameplay preset controls (Z2E STOCK locks them to Hoverbat's values).


// The accessibility settings (6 low health warning, 14 reduced flashing) stay free with every preset.

return (argument0>=0 && argument0<8 && argument0!=6) || argument0==13 || (argument0>=15 && argument0<=25); // 17 to 25: the Redux rules