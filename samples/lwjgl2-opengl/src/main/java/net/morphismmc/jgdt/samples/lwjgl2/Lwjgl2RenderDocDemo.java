package net.morphismmc.jgdt.samples.lwjgl2;

import java.nio.FloatBuffer;
import java.util.Optional;
import net.morphismmc.jgdt.renderdoc.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.*;

/**
 * LWJGL 2 + OpenGL 3.2 Core Profile sample demonstrating jgdt-renderdoc passive attach and active load.
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code SPACE} - Capture current frame via {@link CaptureScope}</li>
 *   <li>{@code T} - Trigger capture for the next frame</li>
 *   <li>{@code ESC} - Exit cleanly</li>
 * </ul>
 */
public final class Lwjgl2RenderDocDemo {

    private static final String VERTEX_SHADER = "#version 150 core\n"
            + "in vec2 aPos;\n"
            + "in vec3 aColor;\n"
            + "uniform float uAngle;\n"
            + "out vec3 vColor;\n"
            + "void main() {\n"
            + "    float c = cos(uAngle);\n"
            + "    float s = sin(uAngle);\n"
            + "    vec2 rotated = vec2(aPos.x * c - aPos.y * s, aPos.x * s + aPos.y * c);\n"
            + "    gl_Position = vec4(rotated, 0.0, 1.0);\n"
            + "    vColor = aColor;\n"
            + "}\n";

    private static final String FRAGMENT_SHADER = "#version 150 core\n"
            + "in vec3 vColor;\n"
            + "out vec4 fragColor;\n"
            + "void main() {\n"
            + "    fragColor = vec4(vColor, 1.0);\n"
            + "}\n";

    private Lwjgl2RenderDocDemo() {}

    public static void main(String[] args) throws Exception {
        boolean attachOnly = false;
        int autoCaptureFrame = -1;

        for (int i = 0; i < args.length; i++) {
            if ("--attach-only".equals(args[i])) {
                attachOnly = true;
            } else if ("--auto-capture".equals(args[i]) && i + 1 < args.length) {
                autoCaptureFrame = Integer.parseInt(args[++i]);
            }
        }

        // RenderDoc MUST be attached/loaded BEFORE Display.create() initializes OpenGL!
        RenderDoc rdoc = attachOnly ? RenderDoc.attach() : RenderDoc.load();
        System.out.println("[jgdt] RenderDoc available=" + rdoc.isAvailable()
                + ", apiVersion=" + rdoc.getApiVersion()
                + ", mode=" + (attachOnly ? "attach" : "load"));

        if (rdoc.isAvailable()) {
            rdoc.setCaptureFilePathTemplate("build/captures/lwjgl2_demo");
            rdoc.setCaptureKeys(InputButton.F12, InputButton.PRINT_SCREEN);
            rdoc.maskOverlayBits(OverlayBits.NONE, OverlayBits.DEFAULT);
            rdoc.setCaptureOptionU32(CaptureOption.API_VALIDATION, 1);
            System.out.println("[jgdt] Capture path template: " + rdoc.getCaptureFilePathTemplate());
        }

        ContextAttribs attribs =
                new ContextAttribs(3, 2).withForwardCompatible(true).withProfileCore(true);

        Display.setDisplayMode(new DisplayMode(800, 600));
        Display.setTitle("jgdt RenderDoc LWJGL 2 (OpenGL 3.2 Core)");
        Display.create(new PixelFormat(), attribs);

        System.out.println("[jgdt] GL_VERSION=" + GL11.glGetString(GL11.GL_VERSION));

        int program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        int angleLoc = GL20.glGetUniformLocation(program, "uAngle");

        float[] vertices = {
            0.0f, 0.6f, 1.0f, 0.2f, 0.2f,
            -0.6f, -0.5f, 0.2f, 1.0f, 0.2f,
            0.6f, -0.5f, 0.2f, 0.4f, 1.0f,
        };
        FloatBuffer vertexBuffer = BufferUtils.createFloatBuffer(vertices.length);
        vertexBuffer.put(vertices).flip();

        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertexBuffer, GL15.GL_STATIC_DRAW);

        int stride = 5 * 4;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, stride, 2L * 4L);
        GL30.glBindVertexArray(0);

        boolean spaceDownLastFrame = false;
        boolean tDownLastFrame = false;
        int frame = 0;

        try {
            while (!Display.isCloseRequested()) {
                if (Keyboard.isKeyDown(Keyboard.KEY_ESCAPE)) {
                    break;
                }
                frame++;

                boolean spaceDown = Keyboard.isKeyDown(Keyboard.KEY_SPACE);
                boolean captureNow =
                        (spaceDown && !spaceDownLastFrame) || (autoCaptureFrame > 0 && frame == autoCaptureFrame);
                spaceDownLastFrame = spaceDown;

                boolean tDown = Keyboard.isKeyDown(Keyboard.KEY_T);
                if (tDown && !tDownLastFrame) {
                    rdoc.triggerCapture();
                    System.out.println("[jgdt] Triggered next-frame capture.");
                }
                tDownLastFrame = tDown;

                float angle = frame * 0.03f;
                if (captureNow) {
                    try (CaptureScope scope = rdoc.captureFrame()) {
                        scope.setTitle("LWJGL2 Core Profile Frame " + frame);
                        renderFrame(program, angleLoc, vao, angle);
                        Display.update();
                    }
                    int count = rdoc.getNumCaptures();
                    System.out.println("[jgdt] CaptureScope completed. Total captures=" + count);
                    if (count > 0) {
                        Optional<CaptureInfo> info = rdoc.getCapture(count - 1);
                        if (info.isPresent()) {
                            System.out.println("[jgdt] Latest capture: " + info.get());
                        }
                    }
                } else {
                    renderFrame(program, angleLoc, vao, angle);
                    Display.update();
                }

                Display.sync(60);

                if (autoCaptureFrame > 0 && frame >= autoCaptureFrame) {
                    break;
                }
            }
        } finally {
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(vbo);
            GL20.glDeleteProgram(program);
            Display.destroy();
        }
    }

    private static void renderFrame(int program, int angleLoc, int vao, float angle) {
        GL11.glClearColor(0.08f, 0.09f, 0.12f, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL20.glUseProgram(program);
        GL20.glUniform1f(angleLoc, angle);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    private static int createProgram(String vertexSrc, String fragmentSrc) {
        int vs = compileShader(GL20.GL_VERTEX_SHADER, vertexSrc);
        int fs = compileShader(GL20.GL_FRAGMENT_SHADER, fragmentSrc);
        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, vs);
        GL20.glAttachShader(prog, fs);
        GL20.glBindAttribLocation(prog, 0, "aPos");
        GL20.glBindAttribLocation(prog, 1, "aColor");
        GL20.glLinkProgram(prog);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Program link failed: " + GL20.glGetProgramInfoLog(prog, 4096));
        }
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        return prog;
    }

    private static int compileShader(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Shader compile failed: " + GL20.glGetShaderInfoLog(shader, 4096));
        }
        return shader;
    }
}
