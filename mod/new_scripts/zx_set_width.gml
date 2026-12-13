/// zx_set_width()
// ZX: DISPLAY > PICTURE WIDTH, applied while the game runs.
// The width is normally read once at launch, and many things keep their own copy of it.
// This refreshes those copies. The file select screen is rebuilt in FileSelect_Room_Start().
// Returns false if it has to wait. zx_hotkeys_update() then tries again every frame.

var _NEW = zx_calc_width(g.zx_val[9]);
var _OLD = global.zx_base_w;
var _i, _val;

g.zx_width_pending = false;
if (_NEW==_OLD) return true;


// -------------------------------------------------------------------------------
// Not now: outside of side view scenes, while leaving a scene, around a boss (its arena is
// as wide as the picture), or while something other than the scene itself holds the camera.
var _ROOM_LOCK = (g.view_lock_rm&$3)!=0;
if (g.room_type!="A" 
||  g.ChangeRoom_timer>0 
||  g.exit_leave 
|| !instance_exists(global.pc) 
||  instance_exists(Boss) 
||  g.view_lock_boss 
|| (g.view_lock&$3 && !_ROOM_LOCK) 
||  _ROOM_LOCK!=zx_width_locks(_OLD) )
{
    g.zx_width_pending = true;
    return false;
}


// -------------------------------------------------------------------------------
var _DIFF  = _NEW-_OLD;
var _DIFF_ = (_NEW>>1) - (_OLD>>1);

global.zx_base_w = _NEW; // BASE_GAME_RESOLUTION_W, VIEW_W_WD

with(g)
{
    VIEW_W         = _NEW;
    VIEW_W_        = VIEW_W>>1;
    VIEW_CLMS      = VIEW_W>>3;
    VIEW_PORT_W    = VIEW_W*VIEW_PORT_SCALE;
    MaskWideView_W = VIEW_W_-VIEW_W_OG_;
}

view_wview[0] = g.VIEW_W;
view_wport[0] = g.VIEW_PORT_W;
update_shaders_surf_resize(); // application_surface

with(Surface)
{
    application_surface_w = surface_get_width( application_surface);
    application_surface_h = surface_get_height(application_surface);
    if (surface_exists(srf_app_paused_frame)) surface_free(srf_app_paused_frame);
    srf_app_paused_frame = 0;
}


// -------------------------------------------------------------------------------
// Camera of the current scene
with(g)
{
    view_lock_rm &= ~$3;
    view_lock    &= ~$3;
    if (zx_width_locks(_NEW))
    {
        view_lock_rm |= $3;
        view_lock    |= view_lock_rm;
    }
    
    global.ViewCatchUp_x_duration = 0;
    global.ViewCatchUp_x_time     = 0;
}
set_camera_xy(clamp(global.pc.x-viewW_(), cam_xl_min(),cam_xl_max()), viewYT());
update_view_og();


// -------------------------------------------------------------------------------
with(HUD)
{
    X_BASE             += _DIFF_;
    GROUP1_X           += _DIFF_;
    GROUP2_X           += _DIFF_;
    GROUP3_X           += _DIFF_;
    MP_X               += _DIFF_;
    HP_X               += _DIFF_;
    XP_X               += _DIFF_;
    XP_X2              += _DIFF;
    NextLevel_X        += _DIFF_;
    Levels_XL          += _DIFF_;
    Level_ATK_XL       += _DIFF_;
    Level_MAG_XL       += _DIFF_;
    Level_LIF_XL       += _DIFF_;
    SpellQueued_ICON_X += _DIFF_;
    SpellQueued_TEXT_X += _DIFF_;
}


// -------------------------------------------------------------------------------
// Overworld: how much of the map is drawn. Same sums as in Overworld_Create()
with(global.OVERWORLD)
{
    DRAW_W  = BASE_GAME_RESOLUTION_W>>SHIFT;
    DRAW_W +=  (DRAW_W &$1) ^ $1; // round up to odd
    DRAW_W += VIEW_PAD <<1;
    DRAW_W  =   DRAW_W <<SHIFT;
    DRAW_W_ =   DRAW_W >>1;
    DRAW_CLMS   =  DRAW_W>>SHIFT;
    OW_CLMS_PAD = (DRAW_CLMS>>1) + 1;
    CAM_X  = DRAW_W_ - g.VIEW_W_;
    rmC_W  = g.VIEW_W;
    ROOM_W = DRAW_W;
    ds_grid_resize(dg_tid, DRAW_CLMS,DRAW_ROWS);
}


// -------------------------------------------------------------------------------
// Falling scene. Its pictures are drawn again by p_Draw_1() once they are gone
var _STRIPE = val(global.FallScene_dm[?"_Stripe"+STR_Width], 8);
global.FallScene_dm[?"1"+STR_Image+STR_Width] = viewW();
global.FallScene_dm[?"2"+STR_Image+STR_Width] = ((viewW() div _STRIPE) + sign(viewW() mod _STRIPE)) * _STRIPE;
_val = val(global.FallScene_dm[?STR_Fall+STR_Speed+STR_Default], 2);
global.FallScene_dm[?"2"+STR_Fall+STR_Speed]  = round(_val + (_val*(viewH()/viewW())));
global.FallScene_dm[?STR_Base+"_X"] = ((viewW_()-viewH_()) + global.FallScene_dm[?STR_Base+"_Y"]) - ($06<<3);

if (surface_exists(val(global.FallScene_dm[?"1"+STR_Image],-1))) surface_free(global.FallScene_dm[?"1"+STR_Image]);
if (surface_exists(val(global.FallScene_dm[?"2"+STR_Image],-1))) surface_free(global.FallScene_dm[?"2"+STR_Image]);
if (surface_exists(val(global.FallScene_dm[?STR_Current+STR_Image],-1))) surface_free(global.FallScene_dm[?STR_Current+STR_Image]);
global.FallScene_dm[?"1"+STR_Image] = -1;
global.FallScene_dm[?"2"+STR_Image] = -1;
global.FallScene_dm[?STR_Current+STR_Image] = -1;


// -------------------------------------------------------------------------------
// Rain. Same sums as in g_Create(), drawn again by g_Draw()
_val  = viewW() div global.Rain1_TILE_SIZE;
_val += $2<<1;
_val += ((viewW() mod global.Rain1_TILE_SIZE)!=0) <<1;
global.Rain1_srf_W = global.Rain1_TILE_SIZE * _val;
if (surface_exists(global.Rain1_srf)) surface_free(global.Rain1_srf);
global.Rain1_srf = 0;


// -------------------------------------------------------------------------------
// Sky pieces that follow the camera
for(_i=ds_list_size(g.dl_niao)-1; _i>=0; _i--)
{
    _val = g.dl_niao[|_i];
    if (is_undefined(_val)) continue;//_i
    if(!_val) continue;//_i
    if(!instance_exists(_val)) continue;//_i
    with(_val)
    {
        if (scr_draw==StarSky_1_Draw)
        {
            if (CAM_LOCKED) CLMS = (viewW() div SPR_W) + sign(viewW() mod SPR_W);
        }
        else if (scr_draw==Moon1_draw)
        {
            if (CAM_LOCKED) X_OFF += _DIFF;
        }
    }
}


return true;
