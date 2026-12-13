import * as THREE from 'three';
import { MazeDto } from '../../models/maze-dto.model';
import { Direction } from '../../models/direction.model';
import { Position } from '../../models/position.model';
import { buildTiles, TileView } from '../maze-board/maze-theme';

/** Grid directions as world-space vectors. Cell (x, y) maps to world (x + 0.5, _, y + 0.5). */
export const DIR_VECTORS: Record<Direction, { x: number; z: number }> = {
  UP: { x: 0, z: -1 },
  DOWN: { x: 0, z: 1 },
  LEFT: { x: -1, z: 0 },
  RIGHT: { x: 1, z: 0 },
};

/** View angle for a direction: forward = (sin yaw, 0, cos yaw). */
export function yawOf(direction: Direction): number {
  const v = DIR_VECTORS[direction];
  return Math.atan2(v.x, v.z);
}

export function cellCenter(p: Position, y = 0): THREE.Vector3 {
  return new THREE.Vector3(p.x + 0.5, y, p.y + 0.5);
}

// ------------------------------------------------------------------
// Textures and sprites: the 2D game's own pictures, drawn in the 3D world
// ------------------------------------------------------------------

const ASSETS = '/assets/';
/** Slightly dim tint so sprites do not glow against the dark scene. */
const SPRITE_TINT = 0xd8d0c8;

/** A sprite sheet strip: frames side by side, played by moving the texture offset. */
export interface SheetAnim {
  tex: THREE.Texture;
  frames: number;
  fps: number;
}

export interface BuiltMaze {
  group: THREE.Group;
  anims: SheetAnim[];
  /** Standing sprites that must be nudged towards the camera every frame (see faceCamera). */
  billboards: THREE.Object3D[];
}

/** Loads a picture from public/assets as a crisp (pixel-art friendly) texture. */
export function loadTexture(path: string, onLoad?: (t: THREE.Texture) => void): THREE.Texture {
  const t = new THREE.TextureLoader().load(ASSETS + path, onLoad);
  t.colorSpace = THREE.SRGBColorSpace;
  t.magFilter = THREE.NearestFilter;
  t.minFilter = THREE.NearestFilter;
  t.generateMipmaps = false;
  return t;
}

function spriteMaterial(map: THREE.Texture, alphaTest = 0.2): THREE.SpriteMaterial {
  return new THREE.SpriteMaterial({ map, transparent: true, alphaTest, color: SPRITE_TINT });
}

/**
 * A billboard whose picture is a horizontal strip of frames (like the 2D sprites).
 * Its position is its feet, not its centre.
 * @param path   file under public/assets, e.g. 'sprites/mummy.webp'.
 * @param frames how many frames the strip holds.
 * @param aspect width / height of ONE frame (same numbers as the CSS aspect-ratio).
 * @param height height in cells.
 * @param fps    playback speed.
 * @param alphaTest pixels more transparent than this are cut out (use a tiny value for soft glows).
 */
export function sheetSprite(
  path: string, frames: number, aspect: number, height: number, fps: number, alphaTest = 0.2,
): { sprite: THREE.Sprite; anim: SheetAnim } {
  const tex = loadTexture(path);
  tex.repeat.set(1 / frames, 1);
  const sprite = new THREE.Sprite(spriteMaterial(tex, alphaTest));
  sprite.center.set(0.5, 0);
  sprite.scale.set(height * aspect, height, 1);
  return { sprite, anim: { tex, frames, fps } };
}

/**
 * Places a standing sprite at `base`, slid a little towards the camera (horizontally).
 * A Sprite always faces the camera, so when the camera looks down at it the picture leans
 * back and its top sinks into the wall cell behind it (heads cut off, portals "eaten").
 * Sliding the feet towards the camera makes the picture lean around the middle of its own
 * cell instead, so no part of it ends up inside a wall. Call it every frame, after the
 * camera has been placed. Display only, the game position is not changed.
 * @param obj    the sprite to place.
 * @param base   where its feet really are (centre of its cell, y = 0).
 * @param camera the camera looking at it.
 * @param amount how far to slide, in cells (0.42 keeps it inside its own cell).
 */
export function nudgeTowardCamera(
  obj: THREE.Object3D, base: THREE.Vector3, camera: THREE.Camera, amount = 0.42,
): void {
  const dx = camera.position.x - base.x;
  const dz = camera.position.z - base.z;
  const len = Math.hypot(dx, dz) || 1;
  obj.position.set(base.x + (dx / len) * amount, base.y, base.z + (dz / len) * amount);
}

/** Same as nudgeTowardCamera for a static sprite whose cell centre is in obj.userData['base']. */
export function faceCamera(obj: THREE.Object3D, camera: THREE.Camera): void {
  nudgeTowardCamera(obj, obj.userData['base'] as THREE.Vector3, camera);
}

/** A billboard with a single picture; its width follows the picture's proportions. */
export function imageSprite(path: string, height: number): THREE.Sprite {
  const sprite = new THREE.Sprite();
  sprite.center.set(0.5, 0);
  sprite.scale.set(height, height, 1);
  sprite.material = spriteMaterial(
    loadTexture(path, (t) => {
      const img = t.image as { width: number; height: number };
      sprite.scale.set((height * img.width) / img.height, height, 1);
    }),
  );
  return sprite;
}

/** Shows the frame that belongs to time t (seconds). */
export function playSheet(a: SheetAnim, t: number): void {
  setFrame(a, Math.floor(t * a.fps) % a.frames);
}

export function setFrame(a: SheetAnim, frame: number): void {
  a.tex.offset.x = frame / a.frames;
}

export function disposeObject(root: THREE.Object3D): void {
  root.traverse((o) => {
    const mesh = o as THREE.Mesh;
    mesh.geometry?.dispose();
    const mats = Array.isArray(mesh.material) ? mesh.material : mesh.material ? [mesh.material] : [];
    for (const m of mats) {
      (m as THREE.MeshStandardMaterial).map?.dispose();
      m.dispose();
    }
  });
}

// ------------------------------------------------------------------
// The static maze: floor, walls, props
// ------------------------------------------------------------------

const FLOOR_TILE_PX = 64;
const MAX_LIGHTS = 6;

function tileImagePath(t: TileView): string | null {
  switch (t.type) {
    case 'WALL': return null;
    case 'ENTRANCE': return 'tiles/entrance.webp';
    case 'EXIT': return 'tiles/exit.webp';
    case 'WELL': return 'tiles/well.webp';
    case 'LOOPHOLE': return 'tiles/floor-0.webp';
    default: return `tiles/${t.variant.split(' ')[0]}.webp`; // floor-N / floor-dN
  }
}

function loadImage(path: string): Promise<[string, HTMLImageElement | null]> {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => resolve([path, img]);
    img.onerror = () => resolve([path, null]);
    img.src = ASSETS + path;
  });
}

/** Paints every floor tile of the maze onto one canvas and puts it on the floor material. */
function paintFloor(tiles: TileView[], maze: MazeDto, material: THREE.MeshStandardMaterial): void {
  const paths = [...new Set(tiles.map(tileImagePath).filter((p): p is string => !!p))];
  Promise.all(paths.map(loadImage)).then((loaded) => {
    const images = new Map(loaded);
    const canvas = document.createElement('canvas');
    canvas.width = maze.width * FLOOR_TILE_PX;
    canvas.height = maze.height * FLOOR_TILE_PX;
    const ctx = canvas.getContext('2d')!;
    ctx.imageSmoothingEnabled = false;
    ctx.fillStyle = '#1a120c';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    for (const t of tiles) {
      const path = tileImagePath(t);
      const img = path ? images.get(path) : null;
      if (img) ctx.drawImage(img, t.x * FLOOR_TILE_PX, t.y * FLOOR_TILE_PX, FLOOR_TILE_PX, FLOOR_TILE_PX);
    }
    const tex = new THREE.CanvasTexture(canvas);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.magFilter = THREE.NearestFilter;
    tex.minFilter = THREE.NearestFilter;
    tex.generateMipmaps = false;
    material.map = tex;
    material.color.set(0xffffff);
    material.needsUpdate = true;
  });
}

/** Builds the static part of the world from the maze grid, using the 2D game's pictures. */
export function buildMaze(maze: MazeDto): BuiltMaze {
  const group = new THREE.Group();
  const anims: SheetAnim[] = [];
  const billboards: THREE.Object3D[] = [];
  const tiles = buildTiles(maze).flat();

  // Floor: one plane, painted with the same tiles as the 2D board
  const floorMat = new THREE.MeshStandardMaterial({ color: 0x2a2018, roughness: 1 });
  const floor = new THREE.Mesh(new THREE.PlaneGeometry(maze.width, maze.height), floorMat);
  floor.rotation.x = -Math.PI / 2;
  floor.position.set(maze.width / 2, 0, maze.height / 2);
  group.add(floor);
  paintFloor(tiles, maze, floorMat);

  // Walls: one InstancedMesh per wall picture (wall-0 ... wall-5)
  const byVariant = new Map<string, TileView[]>();
  for (const t of tiles) {
    if (t.type !== 'WALL') continue;
    const key = t.variant.split(' ')[0];
    byVariant.set(key, [...(byVariant.get(key) ?? []), t]);
  }
  const topTex = loadTexture('tiles/wall-0.webp');
  const topMat = new THREE.MeshStandardMaterial({
    map: topTex,
    color: 0x8a7462,          // stone, darker than the wall faces
    emissive: 0x3a2818,       // faint glow so the tops never turn pitch black
    emissiveMap: topTex,
    roughness: 1,
  });
  const m4 = new THREE.Matrix4();
  const color = new THREE.Color();
  for (const [variant, cells] of byVariant) {
    const sideMat = new THREE.MeshStandardMaterial({
      map: loadTexture(`tiles/${variant}.webp`),
      roughness: 1,
    });
    const mesh = new THREE.InstancedMesh(
      new THREE.BoxGeometry(1, 1, 1),
      [sideMat, sideMat, topMat, topMat, sideMat, sideMat],
      cells.length,
    );
    cells.forEach((c, i) => {
      m4.setPosition(c.x + 0.5, 0.5, c.y + 0.5);
      mesh.setMatrixAt(i, m4);
      mesh.setColorAt(i, color.setScalar(0.85 + ((c.x * 7 + c.y * 13) % 4) * 0.05));
    });
    group.add(mesh);
  }

  // Props, portals, exit glow
  let lights = 0;
  const addLight = (x: number, y: number, z: number, hex: number, intensity: number, dist: number) => {
    const l = new THREE.PointLight(hex, intensity, dist, 2);
    l.position.set(x, y, z);
    group.add(l);
  };

  for (const t of tiles) {
    const cx = t.x + 0.5;
    const cz = t.y + 0.5;

    if (t.type === 'WALL' && t.decor) {
      if (t.decor === 'brazier') {
        const { sprite, anim } = sheetSprite('decor/brazier.webp', 5, 54 / 104, 0.9, 8);
        sprite.position.set(cx, 1, cz);
        group.add(sprite);
        anims.push(anim);
      } else {
        const sprite = imageSprite(`decor/${t.decor}.webp`, t.decor.startsWith('rocks') ? 0.45 : 0.9);
        sprite.position.set(cx, 1, cz);
        group.add(sprite);
      }
      if ((t.decor === 'brazier' || t.decor === 'lamp') && lights < MAX_LIGHTS) {
        addLight(cx, 1.8, cz, 0xff9a3c, 6, 5);
        lights++;
      }
    }

    if (t.type === 'LOOPHOLE') {
      const { sprite, anim } = sheetSprite('sprites/portal.webp', 4, 95 / 136, 1, 5, 0.02);
      sprite.material.depthWrite = false; // soft glow blends instead of cutting a hard outline
      sprite.userData['base'] = new THREE.Vector3(cx, 0, cz);
      sprite.position.set(cx, 0, cz);
      group.add(sprite);
      anims.push(anim);
      billboards.push(sprite);
    }

    if (t.type === 'EXIT') {
      addLight(cx, 0.8, cz, 0xffd27a, 5, 4);
    }
  }

  return { group, anims, billboards };
}