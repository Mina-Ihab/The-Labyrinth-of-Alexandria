import * as THREE from 'three';

/**
 * Strategy for placing the camera. The scene never asks "which mode am I in?";
 * it just calls update() on whichever strategy is selected.
 * Adding a mode = one new class + one line in CAMERA_STRATEGIES.
 */
export interface CameraStrategy {
  /** Label shown on the toggle button. */
  readonly label: string;
  /** Whether the hero's own mesh should be drawn (hidden in first person). */
  readonly showHero: boolean;
  /**
   * @param camera the camera to place.
   * @param hero   hero position in world space (centre of his cell, y = 0).
   * @param yaw    view direction; forward = (sin yaw, 0, cos yaw).
   */
  update(camera: THREE.PerspectiveCamera, hero: THREE.Vector3, yaw: number): void;
}

export class FirstPersonCamera implements CameraStrategy {
  readonly label = 'First person';
  readonly showHero = false;
  update(camera: THREE.PerspectiveCamera, hero: THREE.Vector3, yaw: number): void {
    const fx = Math.sin(yaw);
    const fz = Math.cos(yaw);
    // Eye sits slightly behind the cell centre so the near wall never clips the lens.
    camera.position.set(hero.x - fx * 0.15, 0.55, hero.z - fz * 0.15);
    camera.lookAt(hero.x + fx, 0.55, hero.z + fz);
  }
}

export class ThirdPersonCamera implements CameraStrategy {
  readonly label = 'Third person';
  readonly showHero = true;
  update(camera: THREE.PerspectiveCamera, hero: THREE.Vector3, yaw: number): void {
    const fx = Math.sin(yaw);
    const fz = Math.cos(yaw);
    // Walls are 1 high, so a camera at y = 3 never ends up inside one.
    camera.position.set(hero.x - fx * 2, 3.2, hero.z - fz * 2);
    camera.lookAt(hero.x + fx * 0.5, 0.2, hero.z + fz * 0.5);
  }
}

/** Registry: the toggle cycles through these in order. A new camera = one new entry. */
export const CAMERA_STRATEGIES = new Map<string, CameraStrategy>([
  ['third', new ThirdPersonCamera()],
  ['first', new FirstPersonCamera()],
]);
