# Upgrade to version 6

What to do by hand on the server, besides the jar. Each pull request that needs a step adds it here.

1. **Permissions:** in LuckPerms, replace `fireland.command.stats` with `fireland.analytics.view` and `fireland.analytics.map`.
2. **Resource pack:** copy the files of [resource-pack](../resource-pack/README.md) into it, then upload it.
3. **PhatLoots:** convert the items made before version 6, such as the plans. The game does not recognize them otherwise.
   1. Copy the folder `plugins/PhatLoots/LootTables`, because the command writes the files.
   2. Wait one minute after the start, then run `/items convert-loots` with the permission `fireland.item.convert`.
   3. The command shows the names that it could not match. Replace these items by hand, or leave them if they are only objects.

Running the command again is safe: an item that is already converted does not change.
