package dev.hua.ptcglive.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.util.Identifier;

/** Round, fading player skin portrait for the opening VS medal only. */
final class BattleAvatarShader {
    private static ShaderProgram shader;
    private BattleAvatarShader() { }

    static void register() {
        CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
            Identifier.of("ptcglive", "battle_avatar"), VertexFormats.POSITION_TEXTURE_COLOR,
            program -> shader = program));
    }

    static boolean draw(DrawContext context, UUID player, double radius, double opacity) {
        if (shader == null || opacity <= 0 || radius <= 0) return false;
        var client = MinecraftClient.getInstance();
        var handler = client.getNetworkHandler();
        var entry = handler == null ? null : handler.getPlayerListEntry(player);
        var skin = entry != null ? entry.getSkinTextures() : DefaultSkinHelper.getSkinTextures(player);
        context.draw();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        try {
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture(0, skin.texture());
            shader.getUniformOrDefault("Opacity").set((float)Math.clamp(opacity, 0, 1));
            var matrix = context.getMatrices().peek().getPositionMatrix();
            var buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            float half = (float)(radius * .78);
            buffer.vertex(matrix, -half, -half, 0).texture(0, 0).color(-1);
            buffer.vertex(matrix, -half, half, 0).texture(0, 1).color(-1);
            buffer.vertex(matrix, half, half, 0).texture(1, 1).color(-1);
            buffer.vertex(matrix, half, -half, 0).texture(1, 0).color(-1);
            BufferRenderer.drawWithGlobalProgram(buffer.end());
        } finally {
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        }
        return true;
    }
}
