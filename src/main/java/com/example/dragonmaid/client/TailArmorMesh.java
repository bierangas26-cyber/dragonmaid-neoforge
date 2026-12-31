package com.example.dragonmaid.client;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.loading.definition.geometry.object.VertexSet;

final class TailArmorMesh {
    private static final int[][] ISLANDS = new int[][]{
        {75, 35, 4, 5, 6}, {95, 33, 3, 4, 8}, {72, 21, 3, 3, 9}, {94, 20, 2, 2, 8}, {94, 9, 2, 2, 8}, {42, 17, 4, 2, 8}
    };
    static final float SHELL = 0.0075F;

    private TailArmorMesh() {
    }

    static int segment(String name) {
        return switch (name) {
            case "tail_1" -> 0;
            case "tail_2" -> 1;
            case "tail_3" -> 2;
            case "tail_4" -> 3;
            case "tail_5" -> 4;
            case "tail_6" -> 5;
            default -> -1;
        };
    }

    static GeoCube bake(GeoCube source, int segment) {
        Vector3f vector3f = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f vector3f1 = new Vector3f(Float.NEGATIVE_INFINITY);

        for (GeoQuad geoquad : source.quads()) {
            if (geoquad != null) {
                for (GeoVertex geovertex : geoquad.vertices()) {
                    vector3f.min(PoseGeometry.position(geovertex));
                    vector3f1.max(PoseGeometry.position(geovertex));
                }
            }
        }

        Vector3f vector3f3 = new Vector3f(vector3f).add(vector3f1).mul(0.5F);
        VertexSet vertexset = new VertexSet(Vec3.ZERO, new Vec3(1.0, 1.0, 1.0), 0.0);
        GeoQuad[] ageoquad = new GeoQuad[source.quads().length];

        for (int i1 = 0; i1 < ageoquad.length; i1++) {
            GeoQuad geoquad1 = source.quads()[i1];
            if (geoquad1 != null) {
                Direction direction = switch (geoquad1.direction()) {
                    case NORTH -> Direction.UP;
                    case SOUTH -> Direction.DOWN;
                    case UP -> Direction.SOUTH;
                    case DOWN -> Direction.NORTH;
                    default -> geoquad1.direction();
                };
                float[] afloat = rectangle(segment, direction);
                GeoVertex[] corners = vertexset.verticesForQuad(direction, true, false);
                GeoVertex[] uv = new GeoVertex[4];
                for (int v = 0; v < 4; v++) {
                    float u = (afloat[0] + (v == 0 || v == 3 ? afloat[2] : 0)) / 256F;
                    float t = (afloat[1] + (v >= 2 ? afloat[3] : 0)) / 128F;
                    uv[v] = corners[v].withUVs(u, t);
                }
                GeoQuad geoquad2 = new GeoQuad(uv, direction.getStepX(), direction.getStepY(), direction.getStepZ(), direction);
                GeoVertex[] ageovertex = new GeoVertex[4];

                for (int i = 0; i < 4; i++) {
                    Vector3f vector3f2 = PoseGeometry.position(geoquad1.vertices()[i]);
                    int j = vector3f2.x > vector3f3.x ? 1 : 0;
                    int k = vector3f2.y > vector3f3.y ? 1 : 0;
                    int l = vector3f2.z > vector3f3.z ? 1 : 0;
                    GeoVertex geovertex1 = corner(geoquad2, j, 1 - l, k);
                    ageovertex[i] = new GeoVertex(
                        vector3f2.x + (2 * j - 1) * SHELL, vector3f2.y + (2 * k - 1) * SHELL, vector3f2.z + (2 * l - 1) * SHELL,
                        geovertex1.texU(),
                        geovertex1.texV()
                    );
                }

                ageoquad[i1] = new GeoQuad(ageovertex, geoquad1.normalX(), geoquad1.normalY(), geoquad1.normalZ(), geoquad1.direction());
            }
        }

        return new GeoCube(ageoquad, source.pivot(), source.rotation(), source.size());
    }

    private static GeoVertex corner(GeoQuad quad, int x, int y, int z) {
        for (GeoVertex geovertex : quad.vertices()) {
            Vector3f vector3f = PoseGeometry.position(geovertex);
            if (vector3f.x == (float)x && vector3f.y == (float)y && vector3f.z == (float)z) {
                return geovertex;
            }
        }

        throw new IllegalStateException("Tail armor UV corner outside native face");
    }

    private static float[] rectangle(int segment, Direction face) {
        int[] aint = ISLANDS[segment];
        int i = aint[0];
        int j = aint[1];
        int k = aint[2];
        int l = aint[3];
        int i1 = aint[4];

        return switch (face) {
            case NORTH -> new float[]{(float)(i + i1), (float)(j + i1), (float)k, (float)l};
            case SOUTH -> new float[]{(float)(i + i1 + k + i1), (float)(j + i1), (float)k, (float)l};
            case UP -> new float[]{(float)(i + i1), (float)j, (float)k, (float)i1};
            case DOWN -> new float[]{(float)(i + i1 + k), (float)(j + i1), (float)k, (float)(-i1)};
            case WEST -> new float[]{(float)(i + i1 + k), (float)(j + i1), (float)i1, (float)l};
            case EAST -> new float[]{(float)i, (float)(j + i1), (float)i1, (float)l};
            default -> throw new IncompatibleClassChangeError();
        };
    }
}
