package legaming.tech.litematicacenter.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.client.network.ClientPlayerEntity;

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
        private final BlockRotation matchedRotation;

        public ScanResult(BlockPos matchedOrigin, BlockRotation matchedRotation) {
            this.matchedOrigin = matchedOrigin;
            this.matchedRotation = matchedRotation;
        }

        public BlockPos getMatchedOrigin() {
            return matchedOrigin;
        }

        public BlockRotation getMatchedRotation() {
            return matchedRotation;
        }
    }

    public BlockPos rotateOffset(BlockPos offset, BlockRotation rotation) {
        switch (rotation) {
            case NONE: return offset;
            case CLOCKWISE_90: return new BlockPos(-offset.getZ(), offset.getY(), offset.getX());
            case CLOCKWISE_180: return new BlockPos(-offset.getX(), offset.getY(), -offset.getZ());
            case COUNTERCLOCKWISE_90: return new BlockPos(offset.getZ(), offset.getY(), -offset.getX());
        }
        return offset;
    }

    public void scanAsync(
        ClientWorld world,
        StructureFingerprint fingerprint,
        Consumer<ScanResult> onMatchFound
    ) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        
        BlockPos playerPos = player.getBlockPos();
        
        executor.submit(() -> {
            try {
                int renderDistance = MinecraftClient.getInstance().options.getViewDistance().getValue();
                int playerChunkX = playerPos.getX() >> 4;
                int playerChunkZ = playerPos.getZ() >> 4;

                int radius = Math.min(renderDistance, 12); 
                
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        int chunkX = playerChunkX + dx;
                        int chunkZ = playerChunkZ + dz;

                        WorldChunk chunk = world.getChunkManager().getWorldChunk(chunkX, chunkZ, false);
                        if (chunk == null) continue;
                        
                        ChunkSection[] sections = chunk.getSectionArray();
                        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
                            ChunkSection section = sections[sectionIndex];
                            if (section.isEmpty()) continue;

                            int sectionY = chunk.getBottomY() + (sectionIndex << 4);

                            for (int x = 0; x <= 15; x++) {
                                for (int y = 0; y <= 15; y++) {
                                    for (int z = 0; z <= 15; z++) {
                                        int worldX = (chunkX << 4) + x;
                                        int worldY = sectionY + y;
                                        int worldZ = (chunkZ << 4) + z;

                                        BlockPos blockPos = new BlockPos(worldX, worldY, worldZ);
                                        BlockState state = section.getBlockState(x, y, z);

                                        if (state.getBlock() == fingerprint.getAnchorBlock()) {
                                            BlockRotation matchedRotation = verifyCandidate(world, blockPos, fingerprint);
                                            if (matchedRotation != null) {
                                                BlockPos rotatedLocalAnchor = rotateOffset(fingerprint.getAnchorLocalPos(), matchedRotation);
                                                BlockPos matchedOrigin = blockPos.subtract(rotatedLocalAnchor);

                                                ScanResult result = new ScanResult(matchedOrigin, matchedRotation);
                                                MinecraftClient.getInstance().execute(() -> {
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

    private BlockRotation verifyCandidate(
        ClientWorld world,
        BlockPos candidatePos,
        StructureFingerprint fingerprint
    ) {
        double similarityThreshold = LitematicaCenterConfig.INSTANCE.getData().getSimilarityThreshold();

        for (BlockRotation rotation : BlockRotation.values()) {
            int matchCount = 0;
            int totalOffsets = fingerprint.getVerifyOffsets().size();

            if (totalOffsets == 0) continue;

            for (StructureFingerprint.VerifyOffset verifyOffset : fingerprint.getVerifyOffsets()) {
                BlockPos rotatedOffset = rotateOffset(verifyOffset.getOffset(), rotation);
                BlockPos targetPos = candidatePos.add(rotatedOffset);

                if (world.isInBuildLimit(targetPos)) {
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
