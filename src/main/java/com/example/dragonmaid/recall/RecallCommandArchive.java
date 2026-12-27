package com.example.dragonmaid.recall;

import com.example.dragonmaid.command.CompanionCommands;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import net.minecraft.world.phys.Vec3;

final class RecallCommandArchive {
   RecallCommandArchive() {
   }

   static void setup() {
      CompanionCommands.archives((player) -> {
         ArrayList<CompanionCommands.Archived> result = new ArrayList();

         for(RecallLedger.Entry entry : RecallLedger.get(player.serverLevel()).owned(player.getUUID())) {
            LinkedHashMap<String, String> fields = new LinkedHashMap(CompanionCommands.snapshotFields(entry.snapshot()));
            String species = entry.type().endsWith("fire_dragon") ? "fire" : (entry.type().endsWith("ice_dragon") ? "ice" : "lightning");
            fields.put("name", entry.name());
            fields.put("species", species);
            fields.put("uuid", entry.dragon().toString());
            fields.put("owner", entry.owner().toString());
            fields.put("age", entry.ageTicks() / 24000 + " d (" + entry.ageTicks() + " ticks)");
            fields.put("position", entry.dimension() + " " + entry.pos().getX() + " " + entry.pos().getY() + " " + entry.pos().getZ());
            fields.put("state", String.valueOf(entry.state()) + ", " + (entry.humanoid() ? "humanoid" : "dragon") + ", " + (entry.injured() ? "injured" : "healthy") + " (archive)");
            fields.put("knowledge", entry.knowledgeLevel() + " (XP " + entry.knowledge() + ")");
            result.add(new CompanionCommands.Archived(entry.dragon(), species, entry.name(), entry.dimension(), Vec3.atCenterOf(entry.pos()), fields));
         }

         return result;
      }, RecallTracking::changed);
   }
}
