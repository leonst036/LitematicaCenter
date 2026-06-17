package legaming.tech.litematicacenter.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.client.player.LocalPlayer;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class StructureScanner {

    public static final StructureScanner INSTANCE = new StructureScanner();

    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "LitematicaCenter-ScannerThread");
        thread.setDaemon(true);
        return thread;
    });

    public static class ScanResult {
        private final BlockPos matchedOrigin;
        private final Rotation matchedRotation;

        public ScanResult(BlockPos matchedOrigin, Rotation matchedRotation) {
            this.matchedOrigin = matchedOrigin;
            this.matchedRotation = matchedRotation;
        }

        public BlockPos getMatchedOrigin() {
            return matchedOrigin;
        }

        public Rotation getMatchedRotation() {
            return matchedRotation;
        }
    }

    public BlockPos rotateOffset(BlockPos offset, Rotation rotation) {
        switch (rotation) {
            case NONE: return offset;
            case CLOCKWISE_90: return new BlockPos(-offset.getZ(), offset.getY(), offset.getX());
            case CLOCKWISE_180: return new BlockPos(-offset.getX(), offset.getY(), -offset.getZ());
            case COUNTERCLOCKWISE_90: return new BlockPos(offset.getZ(), offset.getY(), -offset.getX());
        }
        return offset;
    }

    public void scanAsync(
        ClientLevel world,
        StructureFingerprint fingerprint,
        Consumer<ScanResult> onMatchFound
    ) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) return;
        
        BlockPos playerPos = player.blockPosition();
        
        executor.submit(() -> {
            try {
                int renderDistance = Minecraft.getInstance().options.renderDistance().get();
                int playerChunkX = playerPos.getX() >> 4;
                int playerChunkZ = playerPos.getZ() >> 4;

                int radius = Math.min(renderDistance, 12); 
                
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        int chunkX = playerChunkX + dx;
                        int chunkZ = playerChunkZ + dz;

                        LevelChunk chunk = world.getChunkSource().getChunk(chunkX, chunkZ, false);
                        if (chunk == null) continue;
                        
                        LevelChunkSection[] sections = chunk.getSections();
                        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
                            LevelChunkSection section = sections[sectionIndex];
                            if (section.hasOnlyAir()) continue;

                            int sectionY = chunk.getMinY() + (sectionIndex << 4);

                            for (int x = 0; x <= 15; x++) {
                                // Scanning inside section (16x16x16)
                                for (int y = 0; y <= 15; y++) {
                                    for (int z = 0; z <= 15; z++) {
                                        int worldX = (chunkX << 4) + x;
                                        int worldY = sectionY + y;
                                        int worldZ = (chunkZ << 4) + z;

                                        BlockPos blockPos = new BlockPos(worldX, worldY, worldZ);
                                        BlockState state = section.getBlockState(x, y, z);

                                        if (state.getBlock() == fingerprint.getAnchorBlock()) {
                                            Rotation matchedRotation = verifyCandidate(world, blockPos, fingerprint);
                                            if (matchedRotation != null) {
                                                BlockPos rotatedLocalAnchor = rotateOffset(fingerprint.getAnchorLocalPos(), matchedRotation);
                                                BlockPos matchedOrigin = blockPos.subtract(rotatedLocalAnchor);

                                                ScanResult result = new ScanResult(matchedOrigin, matchedRotation);
                                                Minecraft.getInstance().execute(() -> {
                                                    onMatchFound.accept(result);
                                                });
                                                return;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private Rotation verifyCandidate(
        ClientLevel world,
        BlockPos candidatePos,
        StructureFingerprint fingerprint
    ) {
        double similarityThreshold = LitematicaCenterConfig.INSTANCE.getData().getSimilarityThreshold();

        for (Rotation rotation : Rotation.values()) {
            int matchCount = 0;
            int totalOffsets = fingerprint.getVerifyOffsets().size();

            if (totalOffsets == 0) continue;

            for (StructureFingerprint.VerifyOffset verifyOffset : fingerprint.getVerifyOffsets()) {
                BlockPos rotatedOffset = rotateOffset(verifyOffset.getOffset(), rotation);
                BlockPos targetPos = candidatePos.offset(rotatedOffset);

                if (!world.isOutsideBuildHeight(targetPos)) {
                    BlockState state = world.getBlockState(targetPos);
                    if (state.getBlock() == verifyOffset.getBlock()) {
                        matchCount++;
                    }
                }
            }

            double similarity = (double) matchCount / totalOffsets;
            if (similarity >= similarityThreshold) {
                return rotation;
            }
        }
        return null;
    }
}
