package com.example.dragonmaid.compat;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

public final class CompanionRelations {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final UUID NIL_UUID = new UUID(0L, 0L);

   private CompanionRelations() {
   }

   public static Set<UUID> protectedOwners(LivingEntity entity) {
      if (entity instanceof OwnableEntity ownable) {
         UUID owner = ownable.getOwnerUUID();
         if (valid(owner)) {
            return Set.of(owner);
         }
      }

      Level var4 = entity.level();
      if (var4 instanceof ServerLevel level) {
         CompanionRelations.McaApi mca = CompanionRelations.McaHolder.API;
         return mca == null ? Set.of() : mca.protectedOwners(entity, level);
      } else {
         return Set.of();
      }
   }

   public static boolean isAlly(EntityDragonBase dragon, LivingEntity candidate) {
      if (candidate != dragon && !dragon.isAlliedTo(candidate)) {
         UUID ownerId = dragon.getOwnerUUID();
         if (valid(ownerId) && ownerId.equals(candidate.getUUID())) {
            return true;
         } else {
            LivingEntity owner = dragon.getOwner();
            if (owner != null && owner.isAlliedTo(candidate)) {
               return true;
            } else {
               Set<UUID> companionOwners = protectedOwners(candidate);
               if (valid(ownerId) && companionOwners.contains(ownerId)) {
                  return true;
               } else {
                  if (owner != null) {
                     for(UUID companionOwnerId : companionOwners) {
                        LivingEntity companionOwner = candidate.level().getPlayerByUUID(companionOwnerId);
                        if (companionOwner != null && owner.isAlliedTo(companionOwner)) {
                           return true;
                        }
                     }
                  }

                  return false;
               }
            }
         }
      } else {
         return true;
      }
   }

   private static boolean valid(UUID uuid) {
      return uuid != null && !NIL_UUID.equals(uuid);
   }

   private static final class McaApi {
      private final Class<?> villagerType;
      private final Method getTree;
      private final Method getOrEmpty;
      private final Method isPlayer;
      private final Method father;
      private final Method mother;
      private final Method children;
      private final Method partner;
      private final Method relationshipState;
      private final Method isMarried;
      private boolean reportedFailure;

      private McaApi(Class<?> villagerType, Class<?> treeType, Class<?> nodeType, Class<?> relationshipType) throws NoSuchMethodException {
         this.villagerType = villagerType;
         this.getTree = treeType.getMethod("get", ServerLevel.class);
         this.getOrEmpty = treeType.getMethod("getOrEmpty", UUID.class);
         this.isPlayer = nodeType.getMethod("isPlayer");
         this.father = nodeType.getMethod("father");
         this.mother = nodeType.getMethod("mother");
         this.children = nodeType.getMethod("children");
         this.partner = nodeType.getMethod("partner");
         this.relationshipState = nodeType.getMethod("getRelationshipState");
         this.isMarried = relationshipType.getMethod("isMarried");
      }

      private static CompanionRelations.McaApi find() {
         ClassLoader loader = CompanionRelations.class.getClassLoader();

         try {
            return new CompanionRelations.McaApi(Class.forName("net.mca.entity.VillagerEntityMCA", false, loader), Class.forName("net.mca.server.world.data.FamilyTree", false, loader), Class.forName("net.mca.server.world.data.FamilyTreeNode", false, loader), Class.forName("net.mca.entity.ai.relationship.RelationshipState", false, loader));
         } catch (ClassNotFoundException var2) {
            return null;
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var3) {
            CompanionRelations.LOGGER.debug("MCA direct-family integration is unavailable for this API", var3);
            return null;
         }
      }

      private Set<UUID> protectedOwners(LivingEntity entity, ServerLevel level) {
         if (!this.villagerType.isInstance(entity)) {
            return Set.of();
         } else {
            try {
               Object tree = this.getTree.invoke((Object)null, level);
               Object node = this.node(tree, entity.getUUID());
               if (node == null) {
                  return Set.of();
               } else {
                  Set<UUID> related = new HashSet();
                  addUuid(related, this.father.invoke(node));
                  addUuid(related, this.mother.invoke(node));
                  Object childIds = this.children.invoke(node);
                  if (childIds instanceof Iterable) {
                     for(Object childId : (Iterable)childIds) {
                        addUuid(related, childId);
                     }
                  }

                  Object state = this.relationshipState.invoke(node);
                  if (state != null && Boolean.TRUE.equals(this.isMarried.invoke(state))) {
                     addUuid(related, this.partner.invoke(node));
                  }

                  Set<UUID> playerIds = new HashSet();

                  for(UUID relative : related) {
                     Object relativeNode = this.node(tree, relative);
                     if (relativeNode != null && Boolean.TRUE.equals(this.isPlayer.invoke(relativeNode))) {
                        playerIds.add(relative);
                     }
                  }

                  return Set.copyOf(playerIds);
               }
            } catch (LinkageError | RuntimeException | ReflectiveOperationException var12) {
               if (!this.reportedFailure) {
                  this.reportedFailure = true;
                  CompanionRelations.LOGGER.debug("Could not read an MCA direct-family relationship", var12);
               }

               return Set.of();
            }
         }
      }

      private Object node(Object tree, UUID uuid) throws ReflectiveOperationException {
         Object result = this.getOrEmpty.invoke(tree, uuid);
         Object var10000;
         if (result instanceof Optional<?> optional) {
            var10000 = optional.orElse(null);
         } else {
            var10000 = null;
         }

         return var10000;
      }

      private static void addUuid(Set<UUID> ids, Object value) {
         if (value instanceof UUID uuid) {
            if (CompanionRelations.valid(uuid)) {
               ids.add(uuid);
            }
         }

      }
   }

   private static final class McaHolder {
      private static final CompanionRelations.McaApi API = CompanionRelations.McaApi.find();

      private McaHolder() {
      }
   }
}
