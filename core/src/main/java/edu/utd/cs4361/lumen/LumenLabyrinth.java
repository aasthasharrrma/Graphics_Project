package edu.utd.cs4361.lumen;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

/** First shell of Lumen Labyrinth: a window, a camera and an empty scene. */
public final class LumenLabyrinth extends ApplicationAdapter {
    private static final float EYE = 1.65f;
    private PerspectiveCamera camera;
    private ModelBatch models;
    private final Array<Model> ownedModels = new Array<>();
    private final Array<ModelInstance> world = new Array<>();
    @Override public void create() {
        models = new ModelBatch();
        camera = new PerspectiveCamera(72, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.position.set(0, EYE, 0);
        camera.lookAt(0, EYE, -5);
        camera.update();
    }
    @Override public void render() {
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.08f); input(dt);
        Gdx.gl.glClearColor(.002f,.005f,.02f,1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        models.begin(camera); for(ModelInstance m:world) models.render(m);
        models.end();
    }
    @Override public void resize(int w,int h){camera.viewportWidth=w;camera.viewportHeight=h;camera.update();}
    @Override public void dispose(){models.dispose();}
}
