package me.cortex.voxy.client.iris;

import com.mojang.renderpearl.backend.opengl.GlTextureView;
import me.cortex.voxy.client.core.gl.GlTexture;
import net.irisshaders.iris.backend.IrisImage;
import net.irisshaders.iris.gl.sampler.GlSampler;
import net.irisshaders.iris.gl.sampler.SamplerHolder;
import net.irisshaders.iris.gl.texture.TextureType;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.minecraft.client.Minecraft;

import java.nio.ByteBuffer;

public class VoxySamplers {
    public static void addSamplers(IrisRenderingPipeline pipeline, SamplerHolder samplers) {
        if (((IGetVoxyPatchData) pipeline).voxy$getPatchData() != null) {
            addDepthSampler(pipeline, samplers, "vxDepthTexOpaque", true);
            addDepthSampler(pipeline, samplers, "vxDepthTexTrans", false);
        }
    }

    private static void addDepthSampler(IrisRenderingPipeline pipeline, SamplerHolder samplers, String name, boolean opaque) {
        var image = new DepthImage((IGetIrisVoxyPipelineData) pipeline, opaque);
        samplers.addTextureSampler(new SamplerHolder.TextureBinding(name, null, () -> GlSampler.NEAREST,
                null, () -> image), false, name);
    }

    // Iris borrows this OpenGL image. Its owner can replace the backing texture on resize.
    private record DepthImage(IGetIrisVoxyPipelineData pipeline, boolean opaque) implements IrisImage {
        private GlTexture texture() {
            var data = this.pipeline.voxy$getPipelineData();
            if (data == null || data.thePipeline == null) {
                return null;
            }
            return (this.opaque ? data.thePipeline.fb : data.thePipeline.fbTranslucent).getDepthTex();
        }

        @Override
        public TextureType getType() {
            return TextureType.TEXTURE_2D;
        }

        @Override
        public int getWidth() {
            var texture = this.texture();
            return texture == null ? Minecraft.getInstance().gameRenderer.mainRenderTarget().width : texture.getWidth();
        }

        @Override
        public int getHeight() {
            var texture = this.texture();
            return texture == null ? Minecraft.getInstance().gameRenderer.mainRenderTarget().height : texture.getHeight();
        }

        @Override
        public int getDepth() {
            return 1;
        }

        @Override
        public long getView() {
            var texture = this.texture();
            if (texture == null) {
                return ((GlTextureView) Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTextureView()).glId();
            }
            return texture.id;
        }

        @Override
        public void upload(ByteBuffer pixels) {
            throw new UnsupportedOperationException("Voxy owns this depth texture");
        }

        @Override
        public void clear() {
            throw new UnsupportedOperationException("Voxy owns this depth texture");
        }

        @Override
        public void close() {
            // The Voxy framebuffer owns the underlying texture.
        }
    }
}
