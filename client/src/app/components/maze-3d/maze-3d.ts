import { Component, effect, ElementRef, input, OnDestroy, viewChild, afterNextRender } from '@angular/core';
import * as THREE from 'three';
import { MazeDto } from '../../models/maze-dto.model';
import { GameStateDto } from '../../models/game-state-dto.model';
import { Direction } from '../../models/direction.model';
import { enemyKind, gemKind, isCellDiscovered } from '../maze-board/maze-theme';
import { CAMERA_STRATEGIES } from './camera-strategies';
import {
  buildMaze, cellCenter, disposeObject, faceCamera, loadTexture, nudgeTowardCamera, playSheet,
  setFrame, sheetSprite, yawOf, SheetAnim,
} from './scene-builder';

interface EnemyView {
  kind: string;
  sprite: THREE.Sprite;
  anim: SheetAnim;
  /** The cell the enemy really is in (world coordinates). */
  target: THREE.Vector3;
  /** Smoothed position gliding towards target; the sprite is drawn slightly in front of it. */
  pos: THREE.Vector3;
}

/**
 * 2.5D view of the maze: walls and floor are 3D, the characters are the 2D game's
 * own sprites standing in the world. Display only: it receives the maze and the
 * game state from the parent and draws them. It never decides anything about the rules.
 */
@Component({
  selector: 'app-maze-3d',
  templateUrl: './maze-3d.html',
  styleUrl: './maze-3d.css',
})
export class Maze3d implements OnDestroy {
  maze = input.required<MazeDto>();
  game = input<GameStateDto | undefined>(undefined);
  /** Key of the active camera strategy ('first' | 'third' | ...). */
  mode = input<string>('third');
  /** The direction the hero is looking (view state kept by the parent). */
  facing = input<Direction>('DOWN');

  private readonly host = viewChild.required<ElementRef<HTMLDivElement>>('host');
  private readonly fogTransform = new THREE.Object3D();

  private renderer?: THREE.WebGLRenderer;
  private scene = new THREE.Scene();
  private camera = new THREE.PerspectiveCamera(70, 1, 0.05, 100);
  private lamp = new THREE.PointLight(0xffaa55, 20, 11, 2);
  private mazeGroup?: THREE.Group;
  private fogOverlay?: THREE.InstancedMesh;
  private fogGeometry?: THREE.BoxGeometry;
  private fogMaterial?: THREE.MeshBasicMaterial;
  private mazeAnims: SheetAnim[] = [];
  // Standing pictures (the loophole portals) that are nudged towards the camera every frame.
  private billboards: THREE.Object3D[] = [];
  private enemyGroup = new THREE.Group();
  private gemGroup = new THREE.Group();
  private enemies: EnemyView[] = [];
  private gemMaterials = new Map<string, THREE.SpriteMaterial>();
  private frame = 0;
  private clock = new THREE.Clock();
  private observer?: ResizeObserver;

  // hero: the same walking strip the 2D board uses (seen from behind)
  private heroAnim!: SheetAnim;
  private heroSprite!: THREE.Sprite;

  // smoothed (animated) values
  private heroPos = new THREE.Vector3();
  private heroTarget = new THREE.Vector3();
  private yaw = 0;
  private hasHero = false;

  constructor() {
    afterNextRender(() => this.init());

    effect(() => {
      const maze = this.maze();
      if (this.renderer) this.rebuildMaze(maze);
    });
    effect(() => {
      const game = this.game();
      if (this.renderer && game) this.syncGame(game);
    });
  }

  private init(): void {
    const el = this.host().nativeElement;
    this.renderer = new THREE.WebGLRenderer({ antialias: true });
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    el.appendChild(this.renderer.domElement);

    this.scene.background = new THREE.Color(0x0a0805);
    this.scene.fog = new THREE.Fog(0x0a0805, 3, 13);
    this.scene.add(new THREE.AmbientLight(0xffffff, 0.5));

    const { sprite, anim } = sheetSprite('sprites/hero-back.webp', 4, 80 / 140, 1, 11);
    this.heroSprite = sprite;
    this.heroAnim = anim;
    this.scene.add(this.lamp, this.heroSprite, this.enemyGroup, this.gemGroup);

    this.observer = new ResizeObserver(() => this.resize());
    this.observer.observe(el);
    this.resize();

    this.rebuildMaze(this.maze());
    const g = this.game();
    if (g) this.syncGame(g);
    this.yaw = yawOf(this.facing());

    this.clock.start();
    this.loop();
  }

  private resize(): void {
    const el = this.host().nativeElement;
    const w = Math.max(el.clientWidth, 1);
    const h = Math.max(el.clientHeight, 1);
    this.renderer?.setSize(w, h);
    this.camera.aspect = w / h;
    this.camera.updateProjectionMatrix();
  }

  private rebuildMaze(maze: MazeDto): void {
    if (this.mazeGroup) {
      this.scene.remove(this.mazeGroup);
      disposeObject(this.mazeGroup);
    }
    const built = buildMaze(maze);
    this.mazeGroup = built.group;
    this.mazeAnims = built.anims;
    this.billboards = built.billboards;
    this.scene.add(this.mazeGroup);
    this.rebuildFog(maze);
  }

  private rebuildFog(maze: MazeDto): void {
    if (this.fogOverlay) {
      this.scene.remove(this.fogOverlay);
      this.fogGeometry?.dispose();
      this.fogMaterial?.dispose();
    }

    const count = maze.width * maze.height;
    this.fogGeometry = new THREE.BoxGeometry(1.005, 2.1, 1.005);
    this.fogMaterial = new THREE.MeshBasicMaterial({ color: 0x070605 });
    this.fogOverlay = new THREE.InstancedMesh(this.fogGeometry, this.fogMaterial, count);
    this.fogOverlay.frustumCulled = false;

    let index = 0;
    for (let y = 0; y < maze.height; y++) {
      for (let x = 0; x < maze.width; x++) {
        this.fogTransform.position.set(x + 0.5, 1.05, y + 0.5);
        this.fogTransform.updateMatrix();
        this.fogOverlay.setMatrixAt(index++, this.fogTransform.matrix);
      }
    }
    this.fogOverlay.instanceMatrix.needsUpdate = true;
    this.scene.add(this.fogOverlay);
  }

  private syncFog(game: GameStateDto): void {
    const overlay = this.fogOverlay;
    if (!overlay) {
      return;
    }

    const maze = this.maze();
    let index = 0;
    for (let y = 0; y < maze.height; y++) {
      for (let x = 0; x < maze.width; x++) {
        const hidden = game.fogOfWar && !isCellDiscovered(game, x, y);
        this.fogTransform.position.set(x + 0.5, hidden ? 1.05 : -1000, y + 0.5);
        this.fogTransform.updateMatrix();
        overlay.setMatrixAt(index++, this.fogTransform.matrix);
      }
    }
    overlay.instanceMatrix.needsUpdate = true;
  }

  /** Mirrors the server state into the scene. */
  private syncGame(game: GameStateDto): void {
    this.syncFog(game);
    this.heroTarget.copy(cellCenter(game.hero));
    if (!this.hasHero) {
      this.heroPos.copy(this.heroTarget);
      this.hasHero = true;
    }

    // Enemies: reuse one sprite per slot, only the target cell changes
    game.enemies.forEach((e, i) => {
      const kind = enemyKind(game.level);
      let view = this.enemies[i];
      const isNew = !view || view.kind !== kind;
      if (isNew) {
        if (view) this.removeEnemy(view);
        const { sprite, anim } = sheetSprite(`sprites/${kind}.webp`, 5, 76 / 108, 1, 5.5);
        view = { kind, sprite, anim, target: new THREE.Vector3(), pos: new THREE.Vector3() };
        this.enemies[i] = view;
        this.enemyGroup.add(sprite);
      }
      view.target.set(e.x + 0.5, 0, e.y + 0.5);
      view.sprite.visible = isCellDiscovered(game, e.x, e.y);
      if (isNew) view.pos.copy(view.target);
    });
    while (this.enemies.length > game.enemies.length) {
      this.removeEnemy(this.enemies.pop()!);
    }

    // Gems: cheap sprites sharing one material per colour
    this.gemGroup.clear();
    for (const g of game.gemsOnBoard) {
      if (!isCellDiscovered(game, g.x, g.y)) {
        continue;
      }
      const kind = gemKind(g.x, g.y);
      let mat = this.gemMaterials.get(kind);
      if (!mat) {
        mat = new THREE.SpriteMaterial({
          map: loadTexture(`items/gem-${kind}.webp`),
          transparent: true,
          alphaTest: 0.2,
        });
        this.gemMaterials.set(kind, mat);
      }
      const sprite = new THREE.Sprite(mat);
      sprite.center.set(0.5, 0);
      sprite.scale.set(0.45, 0.45, 1);
      sprite.position.set(g.x + 0.5, 0.1, g.y + 0.5);
      this.gemGroup.add(sprite);
    }
  }

  private removeEnemy(view: EnemyView): void {
    this.enemyGroup.remove(view.sprite);
    view.anim.tex.dispose();
    view.sprite.material.dispose();
  }

  private loop = (): void => {
    this.frame = requestAnimationFrame(this.loop);
    const dt = Math.min(this.clock.getDelta(), 0.1);
    const t = this.clock.elapsedTime;

    // Hero glides one cell; bigger jumps (loophole / back to entrance) snap instantly.
    if (this.heroPos.distanceTo(this.heroTarget) > 1.6) {
      this.heroPos.copy(this.heroTarget);
    } else {
      this.heroPos.lerp(this.heroTarget, 1 - Math.exp(-dt * 14));
    }
    const moving = this.heroPos.distanceTo(this.heroTarget) > 0.03;

    // Turn by the shortest way round.
    const target = yawOf(this.facing());
    const delta = ((target - this.yaw + Math.PI * 3) % (Math.PI * 2)) - Math.PI;
    this.yaw += delta * (1 - Math.exp(-dt * 12));

    // Animated pictures
    this.mazeAnims.forEach((a) => playSheet(a, t));
    setFrame(this.heroAnim, moving ? Math.floor(t * 11) % this.heroAnim.frames : 0);
    for (const e of this.enemies) {
      playSheet(e.anim, t);
      if (e.pos.distanceTo(e.target) > 1.6) e.pos.copy(e.target);
      else e.pos.lerp(e.target, 1 - Math.exp(-dt * 10));
    }
    this.gemGroup.children.forEach((g, i) => (g.position.y = 0.12 + Math.sin(t * 3 + i) * 0.05));

    this.lamp.position.set(this.heroPos.x, 1.3, this.heroPos.z);

    const strategy = CAMERA_STRATEGIES.get(this.mode()) ?? CAMERA_STRATEGIES.get('third')!;
    this.heroSprite.visible = strategy.showHero;
    strategy.update(this.camera, this.heroPos, this.yaw);

    // Standing pictures lean back when the camera looks down at them, and their top would
    // sink into the wall behind. Slide their feet towards the camera (display only), after
    // the camera has been placed for this frame.
    nudgeTowardCamera(this.heroSprite, this.heroPos, this.camera);
    for (const e of this.enemies) nudgeTowardCamera(e.sprite, e.pos, this.camera);
    for (const b of this.billboards) faceCamera(b, this.camera);

    this.renderer?.render(this.scene, this.camera);
  };

  ngOnDestroy(): void {
    cancelAnimationFrame(this.frame);
    this.observer?.disconnect();
    if (this.mazeGroup) disposeObject(this.mazeGroup);
    this.fogGeometry?.dispose();
    this.fogMaterial?.dispose();
    this.renderer?.dispose();
    this.renderer?.forceContextLoss(); // free the GPU context right away (browsers allow ~16)
    this.renderer?.domElement.remove();
  }
}