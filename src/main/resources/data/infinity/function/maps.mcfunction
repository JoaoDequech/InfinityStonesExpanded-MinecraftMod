execute unless score global mapsGiven matches 1 run execute as @e[type=minecraft:villager,tag=!giveninfinitymaps] run function infinity:map_give

execute as @a if items entity @s container.* minecraft:map[minecraft:custom_data~{sanctummap:1b}] run function infinity:map_replace_sanctum
execute as @a if items entity @s container.* minecraft:map[minecraft:custom_data~{norsemap:1b}] run function infinity:map_replace_norse
execute as @a if items entity @s container.* minecraft:map[minecraft:custom_data~{moragmap:1b}] run function infinity:map_replace_morag
execute as @a if items entity @s container.* minecraft:map[minecraft:custom_data~{aethermap:1b}] run function infinity:map_replace_aether
execute as @a if items entity @s container.* minecraft:map[minecraft:custom_data~{sanctuarymap:1b}] run function infinity:map_replace_sanctuary