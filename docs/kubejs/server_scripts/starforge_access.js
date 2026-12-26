// Copy to kubejs/server_scripts/starforge_access.js and enable the desired locks
// in config/starforge_enchanting-server.toml. A check may run several times.
StarforgeEvents.access(event => {
    let tag
    switch (String(event.gate)) {
        case 'ENCHANTING':
            tag = 'pack.enchanting'
            break
        case 'OVERENCHANTING':
            tag = 'pack.overenchanting'
            break
        case 'ENCHANTMENT':
            // Vanilla command tags accept "+" but reject ":" and "/".
            tag = 'pack.unlock.' + String(event.enchantmentId).replace(':', '+').replace(/\//g, '++')
            break
        default:
            return
    }
    if (event.hasTag(tag)) event.grant()
})
