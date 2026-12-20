/// zx_xp(xp)
// ZX: Redux rules. The experience an enemy gives, called for the enemy
// itself by GO_set_prop_values().

// Weaker Bubbles are worth 10 instead of 50. Giant Bubbles give none either way.
if (g.zx_val[18] 
&&  object_index==BubbA 
&&  argument0>10 )
{
    return 10;
}

// Every enemy gives some: Wosu and Grunts give nothing in the game.
if (g.zx_val[21] 
&&  argument0==0 
&& (object_index==WosuA || object_index==MoblB) )
{
    return 2;
}

return argument0;
