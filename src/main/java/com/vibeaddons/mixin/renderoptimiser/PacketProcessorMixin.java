// Ported from quoi! 1.6.0 by jcnlk (https://github.com/jcnlk/quoi), GPL-3.0.
// Packet hook based on NoammAddons (https://github.com/Noamm9/NoammAddons), as used by quoi.
package com.vibeaddons.mixin.renderoptimiser;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vibeaddons.features.renderoptimiser.RenderOptimiser;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
public abstract class PacketProcessorMixin {
   @WrapOperation(method = "handle", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V"))
   private void vibe$handle(Packet<?> packet, PacketListener listener, Operation<Void> original) {
      if (listener.flow() == PacketFlow.CLIENTBOUND && RenderOptimiser.cancelPacket(packet)) {
         return;
      }
      original.call(packet, listener);
   }
}
