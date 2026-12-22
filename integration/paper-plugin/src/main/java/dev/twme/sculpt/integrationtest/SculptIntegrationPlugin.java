package dev.twme.sculpt.integrationtest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Shulker;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

public final class SculptIntegrationPlugin extends JavaPlugin {

    private static final NamespacedKey SCULPT_TYPE =
            new NamespacedKey("sculpt", "type");
    private static final NamespacedKey SCULPT_PATH =
            new NamespacedKey("sculpt", "path");

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        try {
            if (args.length == 4 && "inspect".equals(args[0])) {
                inspect(sender, args);
                return true;
            }
            if (args.length == 4 && "fill".equals(args[0])) {
                fill(sender, args);
                return true;
            }
            if (args.length == 4 && "remove-cell".equals(args[0])) {
                removeCell(sender, args);
                return true;
            }
            if (args.length == 5 && "tint".equals(args[0])) {
                tint(sender, args);
                return true;
            }
            if (args.length == 4 && "orphan".equals(args[0])) {
                injectAndReconcileOrphan(sender, args);
                return true;
            }
            if ((args.length == 4 || args.length == 5) && "click".equals(args[0])
                    && sender instanceof Player player) {
                click(player, args);
                return true;
            }
            if (args.length == 1 && "folia-blueprint".equals(args[0])
                    && sender instanceof Player player) {
                foliaBlueprint(player);
                return true;
            }
            if (args.length >= 1 && "shape".equals(args[0])
                    && sender instanceof Player player) {
                shape(player, args);
                return true;
            }
            if (args.length == 1 && "build".equals(args[0])
                    && sender instanceof Player player) {
                build(player);
                return true;
            }
            if (args.length == 1 && "airclick".equals(args[0])
                    && sender instanceof Player player) {
                airClick(player);
                return true;
            }
            if (args.length == 1 && "draw".equals(args[0])
                    && sender instanceof Player player) {
                draw(player);
                return true;
            }
            if (args.length == 8 && "cells".equals(args[0])
                    && sender instanceof Player player) {
                cells(player, args);
                return true;
            }
            if (args.length == 7 && "scan".equals(args[0])
                    && sender instanceof Player player) {
                scan(player, args);
                return true;
            }
            if (args.length >= 1 && "gizmo".equals(args[0])
                    && sender instanceof Player player) {
                gizmo(player, args);
                return true;
            }
            sender.sendMessage("SCULPT_TEST error=usage");
        } catch (ReflectiveOperationException exception) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Sculpt integration reflection failed", exception);
            sender.sendMessage("SCULPT_TEST error=reflection");
        } catch (RuntimeException exception) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Sculpt integration inspection failed", exception);
            sender.sendMessage("SCULPT_TEST error=runtime");
        }
        return true;
    }

    /** Exercise both unsafe cuboid paths from a real Folia-owned player region. */
    private void foliaBlueprint(Player player) throws ReflectiveOperationException {
        World world = player.getWorld();
        int sourceX = player.getLocation().getBlockX();
        int sourceY = player.getLocation().getBlockY();
        int sourceZ = player.getLocation().getBlockZ() + 2;
        int remoteX = sourceX + 4_095;
        Location source = new Location(world, sourceX, sourceY, sourceZ);
        Location remote = new Location(world, remoteX, sourceY, sourceZ);
        world.getBlockAt(source).setType(Material.STONE, false);

        Object manager = invoke(sculpt(), "getBlueprintManager");
        if (!"CUBOID".equals(String.valueOf(
                invokeWithArgs(manager, "getSelectionMode", player)))) {
            invokeWithArgs(manager, "toggleSelectionMode", player);
        }

        invokeWithArgs(manager, "selectFirstCorner", player, source, null);
        invokeWithArgs(manager, "selectSecondCorner", player, source);
        Method create = method(manager, "createBlueprintFromSelection", 3);
        @SuppressWarnings({"rawtypes", "unchecked"})
        Object visibility = Enum.valueOf(
            (Class<? extends Enum>) create.getParameterTypes()[2], "PRIVATE");
        Object localBlueprint = create.invoke(manager, player, "folia-local", visibility);
        Object expandedBlueprint = replaceRecordComponent(
            localBlueprint, "sizeX", 4_096);
        Object settings = invoke(manager, "defaultPasteSettings");
        Object pasteError = method(manager, "pasteBlueprint", 4).invoke(
            manager, player, expandedBlueprint, source, settings);

        invokeWithArgs(manager, "clearSelection", player);
        invokeWithArgs(manager, "selectFirstCorner", player, source, null);
        invokeWithArgs(manager, "selectSecondCorner", player, remote);
        Object saveError = method(manager, "saveBlueprint", 4).invoke(
            manager, player, "folia-cross-region", false, null);
        invokeWithArgs(manager, "clearSelection", player);

        boolean localOwned = Bukkit.isOwnedByCurrentRegion(
            world, sourceX >> 4, sourceZ >> 4);
        boolean remoteOwned = Bukkit.isOwnedByCurrentRegion(
            world, remoteX >> 4, sourceZ >> 4);
        player.sendMessage("SCULPT_TEST foliaBlueprint=true"
            + ";localOwned=" + localOwned
            + ";remoteOwned=" + remoteOwned
            + ";pasteError=" + pasteError
            + ";saveError=" + saveError
            + ";source=" + world.getBlockAt(source).getType());
    }

    private void inspect(CommandSender sender, String[] args)
            throws ReflectiveOperationException {
        Target target = target(args);
        Object block = findBlock(target);
        if (block == null) {
            sender.sendMessage("SCULPT_TEST active=false;x=" + target.x
                    + ";y=" + target.y + ";z=" + target.z
                    + ";block=" + target.world.getBlockAt(
                            target.x, target.y, target.z).getType()
                    + ";raw=" + nearbyRawEntities(target));
            return;
        }

        Object root = publicField(block, "root").get(block);
        List<?> occupiedLeaves = list(invoke(root, "collectLeaves"));
        List<Object> leaves = allLeaves(root);
        int removed = 0;
        List<String> signatureParts = new ArrayList<>();
        for (Object leaf : leaves) {
            String path = String.valueOf(invoke(leaf, "pathAsString"));
            boolean isRemoved = (boolean) invoke(leaf, "isRemoved");
            if (isRemoved) removed++;
            Object blockData = invoke(leaf, "blockData");
            signatureParts.add(path + "=" + isRemoved + "="
                    + (blockData == null ? "<original>" : blockData));
        }
        signatureParts.sort(Comparator.naturalOrder());

        boolean shulkerMode = publicField(block, "shulkerMode").getBoolean(block);
        boolean fullCollision = (boolean) invoke(block, "usesFullBlockCollision");
        boolean entityCollision = (boolean) invoke(block, "usesEntityCollision");
        int collisionEntities = (int) invoke(block, "collisionEntityCount");
        Object clickProxy = invoke(block, "clickProxy");
        String clickProxyY = clickProxy instanceof Interaction interaction
                ? Double.toString(interaction.getLocation().getY()) : "none";
        Object rootHandle = publicField(block, "rootEntity").get(block);
        ItemDisplay rootEntity = null;
        if (rootHandle != null) {
            Object entity = invoke(rootHandle, "entity");
            if (entity instanceof ItemDisplay display) rootEntity = display;
        }

        Map<String, Integer> nearby = nearbySculptEntities(target);
        DisplayCounts displays = displayCounts(target, rootEntity);
        sender.sendMessage("SCULPT_TEST active=true"
                + ";x=" + target.x + ";y=" + target.y + ";z=" + target.z
                + ";state=" + publicField(block, "state").get(block)
                + ";shulker=" + shulkerMode
                + ";mixed=" + invoke(block, "isMixed")
                + ";tintArgb=" + String.format("%08X",
                        publicField(block, "tintArgb").getInt(block))
                + ";leaves=" + leaves.size()
                + ";occupied=" + occupiedLeaves.size()
                + ";removed=" + removed
                + ";signature=" + digest(signatureParts)
                + ";block=" + target.world.getBlockAt(
                        target.x, target.y, target.z).getType()
                + ";fullCollision=" + fullCollision
                + ";entityCollision=" + entityCollision
                + ";collisionEntities=" + collisionEntities
                + ";clickProxy=" + valid(clickProxy)
                + ";clickProxyY=" + clickProxyY
                + ";rootValid=" + valid(rootEntity)
                + ";rootPassengers="
                + (rootEntity == null ? -1 : rootEntity.getPassengers().size())
                + ";rootDisplays=" + displays.roots
                + ";leafDisplays=" + displays.leaves
                + ";orphanLeaves=" + displays.orphans
                + ";nearby=" + nearby);
    }

    private void injectAndReconcileOrphan(CommandSender sender, String[] args)
            throws ReflectiveOperationException {
        Target target = target(args);
        Object block = findBlock(target);
        if (block == null) {
            sender.sendMessage("SCULPT_TEST orphan=false;reason=missing");
            return;
        }
        Object rootHandle = publicField(block, "rootEntity").get(block);
        if (rootHandle == null || !(invoke(rootHandle, "entity") instanceof ItemDisplay root)) {
            sender.sendMessage("SCULPT_TEST orphan=false;reason=root");
            return;
        }
        ItemDisplay source = root.getPassengers().stream()
            .filter(ItemDisplay.class::isInstance)
            .map(ItemDisplay.class::cast)
            .findFirst()
            .orElse(null);
        if (source == null) {
            sender.sendMessage("SCULPT_TEST orphan=false;reason=leaf");
            return;
        }

        final String path = source.getPersistentDataContainer().get(
            SCULPT_PATH, PersistentDataType.STRING);
        final ItemDisplay orphan = target.world.spawn(
            source.getLocation(), ItemDisplay.class, display -> {
                display.setItemStack(source.getItemStack().clone());
                display.setTransformation(source.getTransformation());
                display.setPersistent(true);
                display.getPersistentDataContainer().set(
                    SCULPT_TYPE, PersistentDataType.STRING, "leaf");
                if (path != null) {
                    display.getPersistentDataContainer().set(
                        SCULPT_PATH, PersistentDataType.STRING, path);
                }
            });
        int before = displayCounts(target, root).orphans;
        sculpt().getClass().getMethod("reconcilePastedEntities", org.bukkit.Chunk.class)
            .invoke(sculpt(), target.world.getChunkAt(target.x >> 4, target.z >> 4));
        int after = displayCounts(target, root).orphans;
        sender.sendMessage("SCULPT_TEST orphan=true"
            + ";spawned=" + orphan.getUniqueId()
            + ";before=" + before
            + ";after=" + after);
    }

    private void fill(CommandSender sender, String[] args)
            throws ReflectiveOperationException {
        Target target = target(args);
        Object block = findBlock(target);
        if (block == null) {
            sender.sendMessage("SCULPT_TEST fill=false;reason=missing");
            return;
        }
        Object root = publicField(block, "root").get(block);
        Object recolored = list(invoke(root, "collectLeaves")).getFirst();
        recolored.getClass().getMethod("setBlockData",
                org.bukkit.block.data.BlockData.class)
                .invoke(recolored, Bukkit.createBlockData(Material.DIRT));
        block.getClass().getMethod("setMixed", boolean.class)
                .invoke(block, true);
        block.getClass().getMethod("restoreRange",
                int.class, int.class, int.class, int.class)
                .invoke(block, 0, 0, 0, 16);
        invoke(block, "repairDisplayEntities");
        invoke(block, "reRender");
        invoke(block, "reconcileCollisionState");
        invoke(block, "markPDCDirty");
        invoke(block, "syncPDC");
        sender.sendMessage("SCULPT_TEST fill=true");
    }

    private void removeCell(CommandSender sender, String[] args)
            throws ReflectiveOperationException {
        Target target = target(args);
        Object block = findBlock(target);
        if (block == null) {
            sender.sendMessage("SCULPT_TEST removeCell=false;reason=missing");
            return;
        }
        Object root = publicField(block, "root").get(block);
        List<?> leaves = list(invoke(root, "collectLeaves"));
        if (leaves.isEmpty()) {
            sender.sendMessage("SCULPT_TEST removeCell=false;reason=empty");
            return;
        }
        Object leaf = leaves.getFirst();
        block.getClass().getMethod("remove", leaf.getClass()).invoke(block, leaf);
        sender.sendMessage("SCULPT_TEST removeCell=true");
    }

    private void tint(CommandSender sender, String[] args)
            throws ReflectiveOperationException {
        Target target = target(args);
        Material renderedMaterial = Material.matchMaterial(args[4]);
        if (renderedMaterial == null) {
            sender.sendMessage("SCULPT_TEST tint=false;reason=material");
            return;
        }
        Class<?> reader = Class.forName(
                "dev.twme.sculpt.nms.BlockTintReader", true,
                sculpt().getClass().getClassLoader());
        int tintArgb = (int) reader.getMethod(
                "readAt", org.bukkit.block.Block.class, Material.class).invoke(
                    null,
                    target.world.getBlockAt(target.x, target.y, target.z),
                    renderedMaterial);
        sender.sendMessage("SCULPT_TEST tint=true;tintArgb="
                + String.format("%08X", tintArgb));
    }

    private static List<Object> allLeaves(Object root)
            throws ReflectiveOperationException {
        List<Object> leaves = new ArrayList<>();
        root.getClass().getMethod("collectAllLeaves", List.class)
                .invoke(root, leaves);
        return leaves;
    }

    private void click(Player player, String[] args) throws ReflectiveOperationException {
        Target target = target(args);
        final boolean shulkerLeft = args.length == 5
                && "shulker-left".equalsIgnoreCase(args[4]);
        final boolean shulkerRight = args.length == 5
                && ("shulker-right".equalsIgnoreCase(args[4])
                        || "shulker-sneak-right".equalsIgnoreCase(args[4]));
        final boolean sneakRight = args.length == 5
                && ("sneak-right".equalsIgnoreCase(args[4])
                        || "shulker-sneak-right".equalsIgnoreCase(args[4]));
        final boolean topRightNorthWest = args.length == 5
                && "top-right-nw".equalsIgnoreCase(args[4]);
        final boolean topRightSouthEast = args.length == 5
                && "top-right-se".equalsIgnoreCase(args[4]);
        final boolean shulkerRoute = shulkerLeft || shulkerRight;
        final Action action = args.length == 5
                && ("right".equalsIgnoreCase(args[4]) || shulkerRight || sneakRight
                        || topRightNorthWest || topRightSouthEast)
                ? Action.RIGHT_CLICK_BLOCK : Action.LEFT_CLICK_BLOCK;
        final boolean previouslySneaking = player.isSneaking();
        if (sneakRight) player.setSneaking(true);
        Location standing = topRightNorthWest || topRightSouthEast
                ? new Location(target.world,
                        target.x + (topRightNorthWest ? 0.25 : 0.75),
                        target.y + 3.0,
                        target.z + (topRightNorthWest ? 0.25 : 0.75))
                : new Location(target.world,
                        target.x + 0.5, target.y, target.z + 3.5);
        Vector eye = standing.toVector().add(
                new Vector(0, player.getEyeHeight(), 0));
        Vector direction = (topRightNorthWest || topRightSouthEast
                ? new Vector(
                        target.x + (topRightNorthWest ? 0.25 : 0.75),
                        topRightNorthWest ? target.y + 1.0 : target.y,
                        target.z + (topRightNorthWest ? 0.25 : 0.75))
                : new Vector(target.x + 0.5, target.y + 0.5, target.z + 0.5))
                .subtract(eye);
        standing.setDirection(direction);
        player.teleport(standing);

        org.bukkit.block.Block aimed = player.getTargetBlockExact(5);
        Plugin sculpt = sculpt();
        boolean sculptMode = (boolean) sculpt.getClass()
                .getMethod("isSculptMode", Player.class).invoke(sculpt, player);
        final Entity clickEntity = shulkerRoute
                ? findShulker(target) : findInteraction(target);
        final boolean cancelled;
        final String route;
        try {
            if (clickEntity != null) {
                route = shulkerRoute ? "shulker" : "entity";
                if (action == Action.RIGHT_CLICK_BLOCK) {
                    PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(
                            player, clickEntity, EquipmentSlot.HAND);
                    Bukkit.getPluginManager().callEvent(event);
                    cancelled = event.isCancelled();
                } else {
                    DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                            .withCausingEntity(player)
                            .withDirectEntity(player)
                            .build();
                    EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(
                            player, clickEntity, DamageCause.ENTITY_ATTACK, source, 1.0);
                    Bukkit.getPluginManager().callEvent(event);
                    cancelled = event.isCancelled();
                }
            } else {
                route = "block";
                PlayerInteractEvent event = new PlayerInteractEvent(
                        player, action,
                        player.getInventory().getItemInMainHand(),
                        target.world.getBlockAt(target.x, target.y, target.z),
                        BlockFace.UP, EquipmentSlot.HAND);
                Bukkit.getPluginManager().callEvent(event);
                cancelled = event.isCancelled();
            }
        } finally {
            if (sneakRight) player.setSneaking(previouslySneaking);
        }
        player.sendMessage("SCULPT_TEST click=true;action=" + action
                + ";route=" + route
                + ";cancelled=" + cancelled
                + ";sneaking=" + sneakRight
                + ";mode=" + sculptMode
                + ";aimed=" + (aimed == null ? "null"
                        : aimed.getX() + "," + aimed.getY() + "," + aimed.getZ()
                                + ":" + aimed.getType()));
    }

    /**
     * Drive the transform gizmo from the real editor session. This is the only
     * way to exercise picking and dragging end to end, because they depend on
     * the live eye ray and the editor tick.
     */
    private void gizmo(Player player, String[] args) throws ReflectiveOperationException {
        Object session = editorSession(player);
        if (session == null) {
            player.sendMessage("SCULPT_TEST gizmo=false;error=no_session");
            return;
        }
        switch (args[1]) {
            case "select" -> {
                invokeWithArgs(session, "selectTool", toolId("TRANSFORM"));
                // A one-block selection three blocks in front of the player.
                Location at = player.getLocation().add(
                    player.getLocation().getDirection().setY(0).normalize().multiply(3));
                long vx = (long) Math.floor(at.getX() * 16);
                long vy = (long) Math.floor(at.getY() * 16);
                long vz = (long) Math.floor(at.getZ() * 16);
                Object box = voxelBox(vx, vy, vz, 16);
                invokeWithArgs(session, "setSelection", box);
                player.sendMessage("SCULPT_TEST gizmo=select;box="
                    + vx + "," + vy + "," + vz);
            }
            case "aim" -> {
                // Aim the player at the gizmo handle named by args[2].
                Object box = invoke(session, "selection");
                if (box == null) {
                    player.sendMessage("SCULPT_TEST gizmo=false;error=no_selection");
                    return;
                }
                double px = ((long) component(box, "minX") + (long) component(box, "maxX")) / 32.0;
                double py = ((long) component(box, "minY") + (long) component(box, "maxY")) / 32.0;
                double pz = ((long) component(box, "minZ") + (long) component(box, "maxZ")) / 32.0;
                double[] offset = handleOffset(args[2]);
                if (args.length >= 4) {
                    // A rotation offset in degrees, for sweeping a ring.
                    double degrees = Double.parseDouble(args[3]);
                    double radians = Math.toRadians(degrees);
                    offset = new double[]{
                        Math.cos(radians) * 1.75, 0, Math.sin(radians) * 1.75};
                }
                Location standing = player.getLocation().clone();
                // Teleport first so the direction is computed from the eye the
                // player will actually look from, then aim from there.
                player.teleport(standing);
                Location eye = player.getEyeLocation();
                // Handles are a fixed size, so the aim point is the raw offset.
                Location aim = new Location(player.getWorld(),
                    px + offset[0], py + offset[1], pz + offset[2]);
                standing.setDirection(aim.toVector().subtract(eye.toVector()));
                player.teleport(standing);
                player.sendMessage("SCULPT_TEST gizmo=aim;handle=" + args[2]
                    + ";eye=" + eye.getX() + "," + eye.getY() + "," + eye.getZ()
                    + ";aim=" + aim.getX() + "," + aim.getY() + "," + aim.getZ());
            }
            case "tick" -> {
                // Force one editor tick so the gizmo re-picks or drags.
                invokeWithArgs(session, "tick");
                Location look = player.getEyeLocation();
                org.bukkit.util.Vector dir = look.getDirection();
                player.sendMessage("SCULPT_TEST gizmo=tick;hover=" + gizmoValue(session, "hovered")
                    + ";dragging=" + gizmoValue(session, "dragging")
                    + ";eye=" + look.getX() + "," + look.getY() + "," + look.getZ()
                    + ";dir=" + dir.getX() + "," + dir.getY() + "," + dir.getZ());
            }
            case "primary" -> {
                invoke(session, "primary");
                player.sendMessage("SCULPT_TEST gizmo=primary;hover=" + gizmoValue(session, "hovered")
                    + ";dragging=" + gizmoValue(session, "dragging"));
            }
            case "cancel" -> {
                Object tool = invokeWithArgs(session, "tool", toolId("TRANSFORM"));
                Object cancelled = invokeWithArgs(tool, "cancel", session);
                player.sendMessage("SCULPT_TEST gizmo=cancel;cancelled=" + cancelled);
            }
            case "snap" -> {
                // Shift+scroll routes to the tool's adjust, which cycles the
                // rotation snap step.
                invokeWithArgs(session, "adjust", 1);
                player.sendMessage("SCULPT_TEST gizmo=snap;step=" + gizmoValue(session, "angleStep"));
            }
            case "fill" -> {
                // Put a real block in the selection so an applied transform has
                // something to move.
                Object box = invoke(session, "selection");
                if (box == null) {
                    player.sendMessage("SCULPT_TEST gizmo=false;error=no_selection");
                    return;
                }
                Material material = Material.matchMaterial(args[2]);
                for (long x = (long) component(box, "minX"); x < (long) component(box, "maxX"); x++) {
                    for (long y = (long) component(box, "minY"); y < (long) component(box, "maxY"); y++) {
                        for (long z = (long) component(box, "minZ"); z < (long) component(box, "maxZ"); z++) {
                            player.getWorld().getBlockAt(
                                (int) Math.floorDiv(x, 16), (int) Math.floorDiv(y, 16),
                                (int) Math.floorDiv(z, 16)).setType(material, false);
                        }
                    }
                }
                player.sendMessage("SCULPT_TEST gizmo=fill;material=" + material);
            }
            case "apply" -> {
                invokeWithArgs(session, "secondary", false);
                player.sendMessage("SCULPT_TEST gizmo=apply");
            }
            case "block" -> {
                Location at = new Location(player.getWorld(),
                    Integer.parseInt(args[2]), Integer.parseInt(args[3]), Integer.parseInt(args[4]));
                player.sendMessage("SCULPT_TEST gizmo=block;type="
                    + player.getWorld().getBlockAt(at).getType().getKey());
            }
            case "pos" -> {
                Location at = player.getLocation();
                player.sendMessage("SCULPT_TEST gizmo=pos;x=" + at.getX() + ";y=" + at.getY()
                    + ";z=" + at.getZ() + ";onGround=" + player.isOnGround());
            }
            case "pivot" -> {
                // Where the gizmo is actually drawn: the handles must follow
                // the pending move, not stay on the original selection.
                Object box = invoke(session, "selection");
                if (box == null) {
                    player.sendMessage("SCULPT_TEST gizmo=false;error=no_selection");
                    return;
                }
                Object tool = invokeWithArgs(session, "tool", toolId("TRANSFORM"));
                Object gizmo = publicField(tool, "gizmo").get(tool);
                Object drawn = invokeWithArgs(gizmo, "drawnPivot", box);
                player.sendMessage("SCULPT_TEST gizmo=pivot"
                    + ";x=" + String.format(java.util.Locale.ROOT, "%.4f", componentDouble(drawn, "x"))
                    + ";y=" + String.format(java.util.Locale.ROOT, "%.4f", componentDouble(drawn, "y"))
                    + ";z=" + String.format(java.util.Locale.ROOT, "%.4f", componentDouble(drawn, "z"))
                    + ";degrees=" + String.format(java.util.Locale.ROOT, "%.1f",
                        (double) invoke(gizmo, "degrees")));
            }
            case "state" -> player.sendMessage("SCULPT_TEST gizmo=state"
                + ";hover=" + gizmoValue(session, "hovered")
                + ";dragging=" + gizmoValue(session, "dragging")
                + ";angleStep=" + gizmoValue(session, "angleStep")
                + ";angle=" + gizmoValue(session, "angle")
                + ";offsetX=" + gizmoValue(session, "offsetX")
                + ";offsetY=" + gizmoValue(session, "offsetY")
                + ";offsetZ=" + gizmoValue(session, "offsetZ"));
            default -> player.sendMessage("SCULPT_TEST gizmo=false;error=usage");
        }
    }

    /** The editor session for a player, or {@code null}. */
    /** Place a surface control line straight through the tool. */
    private void shape(Player player, String[] args) throws ReflectiveOperationException {
        Object session = editorSession(player);
        if (session == null) {
            player.sendMessage("SCULPT_TEST shape=false;error=no_session");
            return;
        }
        Object tool = invokeWithArgs(session, "tool", toolId("SHAPE"));
        invokeWithArgs(tool, "configure", shapeType("SURFACE"), 1, 16, false, false);
        List<Object> line = new ArrayList<>();
        for (int index = 2; index + 2 < args.length; index += 3) {
            line.add(new org.joml.Vector3d(
                Double.parseDouble(args[index]),
                Double.parseDouble(args[index + 1]),
                Double.parseDouble(args[index + 2])));
        }
        List<Object> lines = lines(tool);
        if (args.length >= 2 && "new".equals(args[1])) {
            lines.clear();
            lines.add(new ArrayList<>());
        } else if (args.length >= 2 && "line".equals(args[1])) {
            lines.add(new ArrayList<>());
        } else if (lines.isEmpty()) {
            lines.add(new ArrayList<>());
        }
        @SuppressWarnings("unchecked")
        List<Object> current = (List<Object>) lines.getLast();
        current.addAll(line);
        player.sendMessage("SCULPT_TEST shape=ok;lines=" + lines.size()
            + ";points=" + current.size() + ";problem=" + invoke(tool, "validate"));
    }

    /** Build whatever the shape tool currently holds. */
    private void build(Player player) throws ReflectiveOperationException {
        Object session = editorSession(player);
        if (session == null) {
            player.sendMessage("SCULPT_TEST build=false;error=no_session");
            return;
        }
        invokeWithArgs(session, "selectTool", toolId("SHAPE"));
        Object tool = invokeWithArgs(session, "tool", toolId("SHAPE"));
        invokeWithArgs(tool, "secondary", session);
        player.sendMessage("SCULPT_TEST build=ok");
    }

    /** A real left-click in the air while sneaking: this starts the next line. */
    private void airClick(Player player) throws ReflectiveOperationException {
        Object session = editorSession(player);
        if (session == null) {
            player.sendMessage("SCULPT_TEST airclick=false;error=no_session");
            return;
        }
        // The click goes to the active tool, so the shape tool is selected.
        invokeWithArgs(session, "selectTool", toolId("SHAPE"));
        Object tool = invokeWithArgs(session, "tool", toolId("SHAPE"));
        // The target is only recomputed on a tick, so force one first; otherwise
        // the report below describes where the player was looking earlier.
        invokeWithArgs(session, "tick");
        int before = lines(tool).size();
        boolean wasSneaking = player.isSneaking();
        player.setSneaking(true);
        boolean cancelled;
        try {
            PlayerInteractEvent event = new PlayerInteractEvent(
                player, Action.LEFT_CLICK_AIR, player.getInventory().getItemInMainHand(),
                null, BlockFace.UP, EquipmentSlot.HAND);
            Bukkit.getPluginManager().callEvent(event);
            cancelled = event.isCancelled();
        } finally {
            player.setSneaking(wasSneaking);
        }
        player.sendMessage("SCULPT_TEST airclick=ok;before=" + before
            + ";after=" + lines(tool).size()
            + ";cancelled=" + cancelled
            + ";target=" + (invoke(session, "target") != null));
    }

    /**
     * Count the cells inside a box. A cell's collision block can be invisible,
     * so this reports the SculptBlocks themselves as well as world blocks.
     */
    private void scan(Player player, String[] args) throws ReflectiveOperationException {
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]);
        int z0 = Integer.parseInt(args[3]);
        int x1 = Integer.parseInt(args[4]), y1 = Integer.parseInt(args[5]);
        int z1 = Integer.parseInt(args[6]);
        int count = 0;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    if (!player.getWorld().getBlockAt(x, y, z).getType().isAir()) count++;
                }
            }
        }
        int active = 0;
        int activeMinY = Integer.MAX_VALUE, activeMaxY = Integer.MIN_VALUE;
        for (Object sculptBlock : (java.util.Collection<?>) invoke(sculpt(), "getActiveBlocks")) {
            Location at = (Location) publicField(sculptBlock, "pos").get(sculptBlock);
            if (at.getWorld() != player.getWorld()) continue;
            if (at.getBlockX() < x0 || at.getBlockX() > x1
                    || at.getBlockZ() < z0 || at.getBlockZ() > z1) {
                continue;
            }
            active++;
            activeMinY = Math.min(activeMinY, at.getBlockY());
            activeMaxY = Math.max(activeMaxY, at.getBlockY());
        }
        player.sendMessage("SCULPT_TEST scan=ok;active=" + active
            + ";activeMinY=" + (active == 0 ? "-" : activeMinY)
            + ";activeMaxY=" + (active == 0 ? "-" : activeMaxY)
            + ";count=" + count);
    }

    /** What the sculpt tool is drawing. */
    private void draw(Player player) throws ReflectiveOperationException {
        Object session = editorSession(player);
        Object tool = invokeWithArgs(session, "tool", toolId("SCULPT"));
        player.sendMessage("SCULPT_TEST draw=ok;form=" + invoke(tool, "form")
            + ";placed=" + invoke(tool, "placed")
            + ";thickness=" + invoke(tool, "thickness")
            + ";grid=" + invoke(session, "grid")
            + ";target=" + (invoke(session, "target") != null));
    }

    /** Occupied cells inside a box of blocks: their count and bounds, in cells from its corner. */
    private void cells(Player player, String[] args) throws ReflectiveOperationException {
        int grid = Integer.parseInt(args[1]);
        int[] box = new int[6];
        for (int index = 0; index < 6; index++) box[index] = Integer.parseInt(args[index + 2]);
        java.util.Map<List<Integer>, Object> roots = new java.util.HashMap<>();
        for (Object block : (java.util.Collection<?>) invoke(sculpt(), "getActiveBlocks")) {
            Location at = (Location) publicField(block, "pos").get(block);
            if (at.getWorld() == player.getWorld()) {
                roots.put(List.of(at.getBlockX(), at.getBlockY(), at.getBlockZ()),
                    publicField(block, "root").get(block));
            }
        }
        int side = 16 / grid;
        int count = 0;
        int[] min = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] max = {-1, -1, -1};
        for (int x = 0; x < (box[3] - box[0] + 1) * grid; x++) {
            for (int y = 0; y < (box[4] - box[1] + 1) * grid; y++) {
                for (int z = 0; z < (box[5] - box[2] + 1) * grid; z++) {
                    int bx = box[0] + x / grid, by = box[1] + y / grid, bz = box[2] + z / grid;
                    Object root = roots.get(List.of(bx, by, bz));
                    if (root == null) {
                        if (player.getWorld().getBlockAt(bx, by, bz).getType().isAir()) continue;
                    } else {
                        Object leaf = invokeWithArgs(root, "findLeaf", x % grid * side + side / 2,
                            y % grid * side + side / 2, z % grid * side + side / 2);
                        if (leaf == null || (boolean) invoke(leaf, "isRemoved")) continue;
                    }
                    count++;
                    int[] at = {x, y, z};
                    for (int axis = 0; axis < 3; axis++) {
                        min[axis] = Math.min(min[axis], at[axis]);
                        max[axis] = Math.max(max[axis], at[axis]);
                    }
                }
            }
        }
        player.sendMessage("SCULPT_TEST cells=" + count
            + ";min=" + (count == 0 ? "-" : min[0] + "," + min[1] + "," + min[2])
            + ";max=" + max[0] + "," + max[1] + "," + max[2]);
    }

    /** The shape tool's control lines. */
    @SuppressWarnings("unchecked")
    private static List<Object> lines(Object tool) throws ReflectiveOperationException {
        return (List<Object>) invoke(tool, "lines");
    }

    /** The {@code ShapeTool.Type} constant with the given name. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object shapeType(String name) throws ClassNotFoundException {
        Class<? extends Enum> type = (Class<? extends Enum>)
            Class.forName("dev.twme.sculpt.editor.tool.ShapeTool$Type");
        return Enum.valueOf(type, name);
    }

    private Object editorSession(Player player) throws ReflectiveOperationException {
        Object service = invoke(sculpt(), "getEditorService");
        return invokeWithArgs(service, "session", player);
    }

    /** The {@code ToolId} constant with the given name. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object toolId(String name) throws ClassNotFoundException {
        Class<? extends Enum> type = (Class<? extends Enum>)
            Class.forName("dev.twme.sculpt.editor.ToolId");
        return Enum.valueOf(type, name);
    }

    /** A {@code VoxelBox} with the given corner and side. */
    private static Object voxelBox(long x, long y, long z, int side)
            throws ReflectiveOperationException {
        try {
            Class<?> type = Class.forName("dev.twme.sculpt.editor.VoxelBox");
            return type.getConstructor(long.class, long.class, long.class,
                long.class, long.class, long.class).newInstance(
                    x, y, z, x + side, y + side, z + side);
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("VoxelBox is unavailable", exception);
        }
    }

    /** One record component of a box, as a {@code long}. */
    private static long component(Object record, String name)
            throws ReflectiveOperationException {
        return (long) componentDouble(record, name);
    }

    /** One record component as a {@code double}. */
    private static double componentDouble(Object record, String name)
            throws ReflectiveOperationException {
        RecordComponent[] components = record.getClass().getRecordComponents();
        if (components != null) {
            for (RecordComponent component : components) {
                if (component.getName().equals(name)) {
                    return ((Number) component.getAccessor().invoke(record)).doubleValue();
                }
            }
        }
        // JOML vectors expose plain getters rather than record components.
        return ((Number) invoke(record, name)).doubleValue();
    }

    /** The gizmo's offset for a named handle, in handle-geometry units. */
    private static double[] handleOffset(String handle) {
        return switch (handle) {
            case "move_x" -> new double[]{1.0, 0, 0};
            case "move_y" -> new double[]{0, 1.0, 0};
            case "move_z" -> new double[]{0, 0, 1.0};
            case "rotate_y" -> new double[]{1.75, 0, 0};
            case "mirror_x" -> new double[]{-1.5, 0, 0};
            default -> throw new IllegalArgumentException("unknown handle " + handle);
        };
    }

    /** Read a getter off the transform tool's gizmo. */
    private String gizmoValue(Object session, String name) throws ReflectiveOperationException {
        Object tool = invokeWithArgs(session, "tool", toolId("TRANSFORM"));
        Object gizmo = publicField(tool, "gizmo").get(tool);
        Object value = invoke(gizmo, name);
        return value == null ? "null" : String.valueOf(value);
    }

    private Interaction findInteraction(Target target) {
        Location center = new Location(target.world,
                target.x + 0.5, target.y + 0.5, target.z + 0.5);
        for (Entity entity : target.world.getNearbyEntities(center, 0.75, 0.75, 0.75)) {
            if (entity instanceof Interaction interaction
                    && "shulker_interaction".equals(interaction
                            .getPersistentDataContainer()
                            .get(SCULPT_TYPE, PersistentDataType.STRING))
                    && interaction.getLocation().getBlockX() == target.x
                    && interaction.getLocation().getBlockY() == target.y
                    && interaction.getLocation().getBlockZ() == target.z) {
                return interaction;
            }
        }
        return null;
    }

    private Shulker findShulker(Target target) {
        Location center = new Location(target.world,
                target.x + 0.5, target.y + 0.5, target.z + 0.5);
        for (Entity entity : target.world.getNearbyEntities(center, 0.75, 0.75, 0.75)) {
            if (entity instanceof Shulker shulker
                    && "shulker".equals(shulker.getPersistentDataContainer()
                            .get(SCULPT_TYPE, PersistentDataType.STRING))
                    && shulker.getLocation().getBlockX() == target.x
                    && shulker.getLocation().getBlockY() == target.y
                    && shulker.getLocation().getBlockZ() == target.z) {
                return shulker;
            }
        }
        return null;
    }

    private Object findBlock(Target target) throws ReflectiveOperationException {
        Plugin sculpt = sculpt();
        Collection<?> blocks = collection(invoke(sculpt, "getActiveBlocks"));
        for (Object block : blocks) {
            Location location = (Location) publicField(block, "pos").get(block);
            if (location.getWorld() == target.world
                    && location.getBlockX() == target.x
                    && location.getBlockY() == target.y
                    && location.getBlockZ() == target.z) {
                return block;
            }
        }
        return null;
    }

    private Plugin sculpt() {
        Plugin sculpt = Bukkit.getPluginManager().getPlugin("Sculpt");
        if (sculpt == null) throw new IllegalStateException("Sculpt is not loaded");
        return sculpt;
    }

    private Map<String, Integer> nearbySculptEntities(Target target) {
        Map<String, Integer> counts = new TreeMap<>();
        Location center = new Location(target.world,
                target.x + 0.5, target.y + 0.5, target.z + 0.5);
        for (Entity entity : target.world.getNearbyEntities(center, 1.0, 1.0, 1.0)) {
            String type = entity.getPersistentDataContainer().get(
                    SCULPT_TYPE, PersistentDataType.STRING);
            if (type != null) counts.merge(type, 1, Integer::sum);
        }
        return counts;
    }

    private DisplayCounts displayCounts(Target target, ItemDisplay expectedRoot) {
        int roots = 0;
        int leaves = 0;
        int orphans = 0;
        for (Entity entity : target.world.getChunkAt(target.x >> 4, target.z >> 4).getEntities()) {
            if (!(entity instanceof ItemDisplay display)) continue;
            if (display.getLocation().getBlockX() != target.x
                    || display.getLocation().getBlockY() != target.y
                    || display.getLocation().getBlockZ() != target.z) {
                continue;
            }
            String type = display.getPersistentDataContainer().get(
                SCULPT_TYPE, PersistentDataType.STRING);
            if ("root".equals(type)) {
                roots++;
            } else if ("leaf".equals(type)) {
                leaves++;
                if (expectedRoot == null
                        || display.getVehicle() != expectedRoot
                        || !expectedRoot.getPassengers().contains(display)) {
                    orphans++;
                }
            }
        }
        return new DisplayCounts(roots, leaves, orphans);
    }

    private List<String> nearbyRawEntities(Target target) {
        List<String> entities = new ArrayList<>();
        Location center = new Location(target.world,
                target.x + 0.5, target.y + 0.5, target.z + 0.5);
        for (Entity entity : target.world.getNearbyEntities(center, 2.0, 2.0, 2.0)) {
            String type = entity.getPersistentDataContainer().get(
                    SCULPT_TYPE, PersistentDataType.STRING);
            entities.add(entity.getType() + "@"
                    + entity.getLocation().getBlockX() + ","
                    + entity.getLocation().getBlockY() + ","
                    + entity.getLocation().getBlockZ() + ":" + type);
        }
        entities.sort(Comparator.naturalOrder());
        return entities;
    }

    private Target target(String[] args) {
        World world = Bukkit.getWorlds().getFirst();
        return new Target(world, Integer.parseInt(args[1]),
                Integer.parseInt(args[2]), Integer.parseInt(args[3]));
    }

    private static String digest(List<String> values) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String value : values) {
                digest.update(value.getBytes(StandardCharsets.UTF_8));
                digest.update((byte) '\n');
            }
            return HexFormat.of().formatHex(digest.digest()).substring(0, 16);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static boolean valid(Object value) throws ReflectiveOperationException {
        return value != null && (boolean) invoke(value, "isValid");
    }

    private static Object invoke(Object target, String method)
            throws ReflectiveOperationException {
        return method(target, method, 0).invoke(target);
    }

    private static Object invokeWithArgs(Object target, String name, Object... arguments)
            throws ReflectiveOperationException {
        return method(target, name, arguments.length).invoke(target, arguments);
    }

    private static Method method(Object target, String name, int parameterCount)
            throws NoSuchMethodException {
        Method match = null;
        // The editor's session and tool methods are package-private, so the
        // declared methods are searched too and made accessible.
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (Method candidate : type.getDeclaredMethods()) {
                if (!candidate.getName().equals(name)
                        || candidate.getParameterCount() != parameterCount) {
                    continue;
                }
                if (match != null && !sameSignature(match, candidate)) {
                    throw new NoSuchMethodException(
                        target.getClass().getName() + "." + name
                            + " has multiple " + parameterCount + "-argument overloads");
                }
                if (match == null) {
                    candidate.setAccessible(true);
                    match = candidate;
                }
            }
        }
        if (match == null) throw new NoSuchMethodException(
            target.getClass().getName() + "." + name
                + "(" + parameterCount + " arguments)");
        return match;
    }

    /** Whether two methods would erase to the same signature. */
    private static boolean sameSignature(Method left, Method right) {
        Class<?>[] a = left.getParameterTypes();
        Class<?>[] b = right.getParameterTypes();
        if (a.length != b.length) return false;
        for (int index = 0; index < a.length; index++) {
            if (!a[index].equals(b[index])) return false;
        }
        return true;
    }

    private static Object replaceRecordComponent(
            Object source, String componentName, Object replacement)
            throws ReflectiveOperationException {
        RecordComponent[] components = source.getClass().getRecordComponents();
        if (components == null) {
            throw new IllegalArgumentException(source.getClass().getName() + " is not a record");
        }
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        boolean replaced = false;
        for (int index = 0; index < components.length; index++) {
            RecordComponent component = components[index];
            parameterTypes[index] = component.getType();
            arguments[index] = component.getAccessor().invoke(source);
            if (component.getName().equals(componentName)) {
                arguments[index] = replacement;
                replaced = true;
            }
        }
        if (!replaced) throw new NoSuchFieldException(componentName);
        return source.getClass().getConstructor(parameterTypes).newInstance(arguments);
    }

    private static Field publicField(Object target, String name)
            throws NoSuchFieldException {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // Keep walking up the hierarchy.
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    @SuppressWarnings("unchecked")
    private static List<?> list(Object value) {
        return (List<?>) value;
    }

    @SuppressWarnings("unchecked")
    private static Collection<?> collection(Object value) {
        return (Collection<?>) value;
    }

    private record Target(World world, int x, int y, int z) {
    }

    private record DisplayCounts(int roots, int leaves, int orphans) {
    }
}
