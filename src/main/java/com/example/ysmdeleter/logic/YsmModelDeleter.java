package com.example.ysmdeleter.logic;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

public class YsmModelDeleter {

    public static void deleteModel(ServerPlayer requester, String rawModelId) {
        MinecraftServer server = requester.getServer();
        if (server == null) return;

        // 权限校验：单人房主或 OP（权限等级 >= 2）
        if (server.isDedicatedServer() && !requester.hasPermissions(2)) {
            requester.sendSystemMessage(Component.literal("§c[YSM删除] 权限不足，需要管理员权限才能删除服务器模型。"));
            return;
        }

        if (rawModelId == null || rawModelId.isBlank()) {
            requester.sendSystemMessage(Component.literal("§c[YSM删除] 未选中任何模型。"));
            return;
        }

        String modelId = rawModelId.trim();
        if (isBuiltinModel(modelId)) {
            requester.sendSystemMessage(Component.literal("§c[YSM删除] 内置模型不可删除：" + modelId));
            return;
        }

        // 先将所有在线玩家切回默认模型（避免文件占用或渲染异常）
        String shortName = stripPrefix(modelId);
        List<Path> targets = findMatchingModelPaths(modelId, shortName);

        if (targets.isEmpty()) {
            requester.sendSystemMessage(Component.literal("§e[YSM删除] 未在磁盘中找到对应模型文件：" + modelId));
            return;
        }

        // 尝试将正在使用该模型的玩家切回 default
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            String cmd = "ysm model set " + sp.getGameProfile().getName() + " default - true";
            server.getCommands().performPrefixedCommand(
                    server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                    cmd
            );
        }

        int deletedCount = 0;
        for (Path target : targets) {
            try {
                deleteRecursively(target);
                deletedCount++;
            } catch (Throwable ignored) {
            }
        }

        if (deletedCount > 0) {
            // 立即重载 YSM 模型列表
            server.getCommands().performPrefixedCommand(
                    server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                    "ysm model reload"
            );
            requester.sendSystemMessage(Component.literal("§a[YSM删除] 已永久删除模型 §f" + modelId + " §a（共 " + deletedCount + " 处文件）并已重载模型列表。"));
        } else {
            requester.sendSystemMessage(Component.literal("§c[YSM删除] 删除失败，文件可能正被系统占用：" + modelId));
        }
    }

    private static boolean isBuiltinModel(String modelId) {
        String lower = modelId.toLowerCase();
        return lower.equals("default")
                || lower.startsWith("builtin/")
                || lower.startsWith("wine_fox/")
                || lower.startsWith("misc/");
    }

    private static String stripPrefix(String modelId) {
        int idx = modelId.lastIndexOf('/');
        if (idx < 0) idx = modelId.lastIndexOf(':');
        return idx >= 0 ? modelId.substring(idx + 1) : modelId;
    }

    private static List<Path> findMatchingModelPaths(String fullId, String shortName) {
        List<Path> matches = new ArrayList<>();
        Path gameDir = FMLPaths.GAMEDIR.get();
        Path configDir = FMLPaths.CONFIGDIR.get();

        Path[] roots = new Path[]{
                gameDir.resolve("yes_steve_model"),
                configDir.resolve("yes_steve_model"),
                gameDir.resolve("ysm"),
                configDir.resolve("ysm")
        };

        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            scanForMatch(root, fullId, shortName, 0, 5, matches);
        }
        return matches;
    }

    private static void scanForMatch(Path dir, String fullId, String shortName, int depth, int maxDepth, List<Path> out) {
        if (depth > maxDepth || !Files.isDirectory(dir)) return;
        String folderName = dir.getFileName() != null ? dir.getFileName().toString() : "";
        if (folderName.equalsIgnoreCase("cache") || folderName.equalsIgnoreCase("export")) {
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path entry : stream) {
                String fn = entry.getFileName().toString();
                if (fn.startsWith(".")) continue;
                String lower = fn.toLowerCase();

                if (Files.isDirectory(entry)) {
                    if (fn.equalsIgnoreCase(shortName) || (folderName + "/" + fn).equalsIgnoreCase(fullId)) {
                        out.add(entry);
                    } else {
                        scanForMatch(entry, fullId, shortName, depth + 1, maxDepth, out);
                    }
                } else if (lower.endsWith(".ysm") || lower.endsWith(".zip")) {
                    String base = fn.substring(0, fn.length() - 4);
                    if (base.equalsIgnoreCase(shortName) || (folderName + "/" + base).equalsIgnoreCase(fullId)) {
                        out.add(entry);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void deleteRecursively(Path target) throws IOException {
        if (!Files.exists(target)) return;
        if (Files.isDirectory(target)) {
            Files.walkFileTree(target, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        } else {
            Files.deleteIfExists(target);
        }
    }
}
