/// zx_hc_quit()
// ZX: Hardcore mode. Leaving through the quit menu is safe: it costs no
// lives, and the file is saved right away.

g.zx_hc_quitting = true; // Link is set to his death state to leave the scene. It is not a death.
zx_hc_save(false);
