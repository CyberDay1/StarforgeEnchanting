// Enable requireOverenchantingAccess and extraLevels in the Starforge server config.
// A grant from any other rule or listener also unlocks the gate.
StarforgeEvents.access(event => {
    if (String(event.gate) === 'OVERENCHANTING'
            && event.hasTag('pack.master')
            && event.hasAdvancement('minecraft:story/obtain_armor')) {
        event.grant()
    }
})
