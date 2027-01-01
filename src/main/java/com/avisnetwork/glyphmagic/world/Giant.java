package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Masmorra gigante: um molde so. Escolhe chao plano, mar fundo ou ceu livre, e faz alicerce onde o terreno desce. */
public final class Giant extends Structure {
   private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, GlyphMagic.MODID);
   private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, GlyphMagic.MODID);
   public static final Codec<Giant> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i), ResourceLocation.CODEC.fieldOf("molde").forGetter(g -> g.mold), Codec.STRING.fieldOf("lugar").forGetter(g -> g.place), BlockPos.CODEC.fieldOf("origem").forGetter(g -> g.origin)).apply(i, Giant::new));
   public static final RegistryObject<StructureType<Giant>> TYPE = TYPES.register("gigante", () -> () -> CODEC);
   public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("gigante", () -> (StructurePieceType)Piece::new);
   private final ResourceLocation mold;
   private final String place;
   /** Onde fica o (0,0,0) do desenho dentro do molde. */
   private final BlockPos origin;

   private Giant(StructureSettings s, ResourceLocation mold, String place, BlockPos origin) {
      super(s);
      this.mold = mold;
      this.place = place;
      this.origin = origin;
   }

   public static void register(IEventBus bus) {
      TYPES.register(bus);
      PIECES.register(bus);
   }

   @Override
   protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
      ChunkPos k = c.chunkPos();
      int x = k.getMiddleBlockX(), z = k.getMiddleBlockZ(), sea = c.chunkGenerator().getSeaLevel();
      boolean wet = this.place.equals("mar"), sky = this.place.equals("ceu");
      int[] h = new int[9];
      for (int i = 0; i < 9; i++) {
         int d = sky ? 40 : 33;
         h[i] = c.chunkGenerator().getBaseHeight(x + (i % 3 - 1) * d, z + (i / 3 - 1) * d, wet ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
      }

      Arrays.sort(h);
      int y;
      if (wet) {
         if (h[7] > sea - 8) {
            return Optional.empty(); // raso demais para o casco
         }

         y = sea - 1;
      } else if (sky) {
         y = Math.max(200 + c.random().nextInt(6), h[8] + 62); // o conves e o chao da ilha ficam acima das nuvens (192 a 196)
         if (y > 240) {
            return Optional.empty();
         }
      } else {
         if (h[0] <= sea || h[8] - h[0] > 12) {
            return Optional.empty(); // morro ou beira de agua
         }

         y = h[5] - 1;
      }

      BlockPos at = new BlockPos(x, y, z);
      Rotation r = Rotation.getRandom(c.random());
      return Optional.of(new GenerationStub(at, b -> b.addPiece(new Piece(c.structureTemplateManager(), this.mold, at, this.origin, r, !wet && !sky))));
   }

   /** Onde o chao cede, a pedra desce ate encontrar apoio. */
   @Override
   public void afterPlace(WorldGenLevel l, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox box, ChunkPos k, PiecesContainer all) {
      if (this.place.equals("chao")) {
         BoundingBox b = all.calculateBoundingBox();
         BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
         int cx = (b.minX() + b.maxX()) / 2, cz = (b.minZ() + b.maxZ()) / 2, y0 = b.minY() + this.origin.getY() - 4, reach = Math.min(b.getXSpan(), b.getZSpan()) / 2 + 1;
         for (int x = Math.max(box.minX(), b.minX()); x <= Math.min(box.maxX(), b.maxX()); x++) {
            for (int z = Math.max(box.minZ(), b.minZ()); z <= Math.min(box.maxZ(), b.maxZ()); z++) {
               q.set(x, y0, z);
               if (Math.max(Math.abs(x - cx), Math.abs(z - cz)) > reach || l.isEmptyBlock(q)) {
                  continue;
               }

               for (int y = y0 - 1; y > y0 - 26; y--) {
                  q.setY(y);
                  if (!l.isEmptyBlock(q) && !l.getBlockState(q).liquid() && !l.getBlockState(q).canBeReplaced()) {
                     break;
                  }

                  BlockState s = r.nextInt(3) == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                  l.setBlock(q, s, 2);
               }
            }
         }
      }
   }

   /** Troca por magma as fogueiras empilhadas nas chamines, menos a de cima. So mexe no que e da fortaleza. */
   public static int chimneys(net.minecraft.server.level.ServerLevel l, net.minecraft.world.level.chunk.LevelChunk c, java.util.List<BlockPos> fires) {
      var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
      var fort = net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, GlyphMagic.id("fortaleza"));
      int n = 0;
      for (BlockPos p : fires) {
         BlockState s = c.getBlockState(p);
         if (!s.is(Blocks.CAMPFIRE) || s.getValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE) && l.isEmptyBlock(p.above()) && !l.getBlockState(p.north()).is(Blocks.CAMPFIRE) || !l.structureManager().getStructureWithPieceAt(p, fort).isValid()) {
            continue;
         }

         l.setBlock(p, Blocks.MAGMA_BLOCK.defaultBlockState(), 2 | 16);
         n++;
      }

      return n;
   }

   /** Para os testes: quanto custa assentar um pedaco do mundo, do jeito antigo e do novo, e o corte. */
   public static long[] time(net.minecraft.server.level.ServerLevel l, ResourceLocation id) {
      BlockPos at = new BlockPos(600, 220, 600);
      Piece p = new Piece(l.getStructureManager(), id, at, BlockPos.ZERO, Rotation.CLOCKWISE_90, false);
      long a = System.nanoTime();
      p.slices();
      long cut = System.nanoTime() - a, old = 0, now = 0;
      ChunkPos k = new ChunkPos(new BlockPos(p.getBoundingBox().getCenter()));
      for (int i = 0; i < 6; i++) {
         BoundingBox b = new BoundingBox(k.getMinBlockX() + 16 * (i % 2), 200, k.getMinBlockZ(), k.getMaxBlockX() + 16 * (i % 2), 318, k.getMaxBlockZ());
         a = System.nanoTime();
         p.whole(l, b);
         old += System.nanoTime() - a;
         a = System.nanoTime();
         p.postProcess(l, l.structureManager(), l.getChunkSource().getGenerator(), l.random, b, k, at);
         now += System.nanoTime() - a;
      }

      return new long[]{old / 6, now / 6, cut};
   }

   @Override
   public StructureType<?> type() {
      return TYPE.get();
   }

   public static final class Piece extends TemplateStructurePiece {
      Piece(StructureTemplateManager m, ResourceLocation id, BlockPos at, BlockPos origin, Rotation r, boolean dry) {
         super(PIECE.get(), 0, m, id, id.toString(), settings(origin, r, dry), at.subtract(origin));
      }

      private static StructurePlaceSettings settings(BlockPos origin, Rotation r, boolean dry) {
         return new StructurePlaceSettings().setRotation(r).setRotationPivot(new BlockPos(origin.getX(), 0, origin.getZ())).setKeepLiquids(false);
      }

      Piece(StructurePieceSerializationContext c, CompoundTag t) {
         super(PIECE.get(), t, c.structureTemplateManager(), id -> settings(new BlockPos(t.getInt("Ox"), 0, t.getInt("Oz")), Rotation.valueOf(t.getString("Giro")), true));
      }

      /** Cada pedaco do mundo so percorre as colunas que caem nele: o molde inteiro tem 200 mil blocos, e sao 60 pedacos. */
      @Override
      public void postProcess(WorldGenLevel l, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox box, ChunkPos k, BlockPos pivot) {
         this.placeSettings.setBoundingBox(box);
         this.boundingBox = this.template.getBoundingBox(this.placeSettings, this.templatePosition);
         for (Slice s : this.slices()) {
            if (BoundingBox.fromCorners(this.at(s.min), this.at(s.max)).intersects(box)) {
               s.part.placeInWorld(l, this.templatePosition, pivot, this.placeSettings, r, 2);
            }
         }
      }

      java.util.List<Slice> slices() {
         return SLICES.computeIfAbsent(this.template, Piece::cut);
      }

      void whole(WorldGenLevel l, BoundingBox box) {
         this.placeSettings.setBoundingBox(box);
         this.template.placeInWorld(l, this.templatePosition, this.templatePosition, this.placeSettings, l.getRandom(), 2);
      }

      private BlockPos at(BlockPos p) {
         return StructureTemplate.calculateRelativePosition(this.placeSettings, p).offset(this.templatePosition);
      }

      private record Slice(StructureTemplate part, BlockPos min, BlockPos max) {
      }

      private static final java.util.Map<StructureTemplate, java.util.List<Slice>> SLICES = new java.util.concurrent.ConcurrentHashMap<>();

      /** Fatias de 16x16 com os blocos nas posicoes originais. */
      private static java.util.List<Slice> cut(StructureTemplate t) {
         CompoundTag all = t.save(new CompoundTag());
         java.util.Map<Long, net.minecraft.nbt.ListTag> cells = new java.util.TreeMap<>();
         for (net.minecraft.nbt.Tag b : all.getList("blocks", 10)) {
            net.minecraft.nbt.ListTag at = ((CompoundTag)b).getList("pos", 3);
            cells.computeIfAbsent(ChunkPos.asLong(at.getInt(0) >> 4, at.getInt(2) >> 4), c -> new net.minecraft.nbt.ListTag()).add(b);
         }

         java.util.List<Slice> out = new java.util.ArrayList<>();
         cells.forEach((c, blocks) -> {
            CompoundTag one = new CompoundTag();
            one.put("size", all.getList("size", 3).copy());
            one.put("palette", all.getList("palette", 10));
            one.put("blocks", blocks);
            one.put("entities", new net.minecraft.nbt.ListTag());
            StructureTemplate s = new StructureTemplate();
            s.load(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), one);
            ChunkPos k = new ChunkPos(c);
            out.add(new Slice(s, new BlockPos(k.x << 4, 0, k.z << 4), new BlockPos((k.x << 4) + 15, t.getSize().getY(), (k.z << 4) + 15)));
         });
         return out;
      }

      @Override
      protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag t) {
         super.addAdditionalSaveData(c, t);
         t.putString("Giro", this.placeSettings.getRotation().name());
         t.putInt("Ox", this.placeSettings.getRotationPivot().getX());
         t.putInt("Oz", this.placeSettings.getRotationPivot().getZ());
      }

      @Override
      protected void handleDataMarker(String s, BlockPos p, ServerLevelAccessor l, RandomSource r, BoundingBox b) {
      }
   }
}
