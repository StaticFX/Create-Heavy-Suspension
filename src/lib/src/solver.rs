use glam::DVec3;

use crate::engine::is_usable_mass;
use crate::sable::MassData;
use crate::suspension::{DAMPING_RATIO, auto_spring_rate, spring_rate};

const SOLVER_ITERATIONS: usize = 32;
const CONVERGED: f64 = 1e-4;
const MAX_SPRING_SPEED: f64 = 5.0;
const SUSPENSION_TRAVEL: f64 = 0.65;
const MAX_STIFFNESS: f64 = 0.5;


#[derive(Clone, Copy, Debug)]
pub struct SolverWheel {
    pub contact: DVec3,
    pub multiplier: f64,
    pub auto_level: bool,
    pub load_fraction: f64,
    pub compression: f64,
    pub age_in_steps: f64,
    pub ride_height: f64,
}

#[derive(Clone, Copy, Debug)]
pub struct BodyVelocity {
    pub linear: DVec3,
    pub angular: DVec3,
}

struct Constraint {
    rotation_axis: DVec3,
    compliance: f64,
    target_velocity: f64,
}

type Impulses = Vec<f64>;

pub fn calculate_impulses(mass: &MassData, wheels: &[SolverWheel], velocity: &BodyVelocity, other_forces: &BodyVelocity, gravity: DVec3, dt: f64) -> Option<Impulses> {
    if !is_usable_mass(mass.total_mass) || dt <= 0.0 {
        return None;
    }

    let constraints: Vec<Option<Constraint>> = wheels
        .iter()
        .map(|wheel| constraint_for(mass, wheel, velocity, other_forces, gravity, ground_up(gravity), dt))
        .collect();

    let active: Vec<usize> = (0..wheels.len()).filter(|&i| constraints[i].is_some()).collect();
    let rows: Vec<&Constraint> = active.iter().filter_map(|&i| constraints[i].as_ref()).collect();
    let count = rows.len();

    let weighted_axes: Vec<DVec3> = rows.iter().map(|row| mass.inverse_inertia * row.rotation_axis).collect();
    let mut couplings = vec![0.0; count * count];
    for i in 0..count {
        for j in 0..count {
            couplings[i * count + j] = mass.inverse_mass + rows[i].rotation_axis.dot(weighted_axes[j]);
        }
    }

    let mut solved = vec![0.0; count];
    for _ in 0..SOLVER_ITERATIONS {
        let mut largest_change: f64 = 0.0;
        let mut largest_impulse: f64 = 0.0;
        for i in 0..count {
            let coupling_row = &couplings[i * count..(i + 1) * count];
            let velocity_change: f64 = coupling_row.iter().zip(&solved).map(|(coupling, impulse)| coupling * impulse).sum();
            let diagonal = coupling_row[i] + rows[i].compliance;
            let residual = rows[i].target_velocity - velocity_change - rows[i].compliance * solved[i];
            let updated = (solved[i] + residual / diagonal).max(0.0);
            largest_change = largest_change.max((updated - solved[i]).abs());
            largest_impulse = largest_impulse.max(updated);
            solved[i] = updated;
        }
        if largest_change <= CONVERGED * largest_impulse.max(1.0) {
            break;
        }
    }

    let mut impulses = vec![0.0; wheels.len()];
    for (row, &wheel) in active.iter().enumerate() {
        impulses[wheel] = solved[row];
    }

    Some(impulses)
}

fn ground_up(gravity: DVec3) -> DVec3 {
    if gravity.length_squared() > 0.0 { -gravity.normalize() } else { DVec3::Y }
}

fn constraint_for(mass: &MassData, wheel: &SolverWheel, velocity: &BodyVelocity, other_forces: &BodyVelocity, gravity: DVec3, up: DVec3, dt: f64) -> Option<Constraint> {
    let lever = wheel.contact - mass.center_of_mass;
    let wheel_velocity = point_velocity(velocity, lever, up);
    let compression = wheel.compression - wheel.age_in_steps * wheel_velocity * dt;
    if compression <= 0.0 {
        return None;
    }

    let load = mass.total_mass * wheel.load_fraction;
    let spring = if wheel.auto_level {
        auto_spring_rate(wheel.multiplier, load, gravity.length())
    } else {
        spring_rate(wheel.multiplier)
    };
    let spring = if load > 0.0 { spring.min(MAX_STIFFNESS * load / (dt * dt)) } else { spring };
    let damping = 2.0 * DAMPING_RATIO * (spring * load.max(0.0)).sqrt();
    let response = spring * dt + damping;
    if response <= 0.0 {
        return None;
    }

    let held = held_compression(wheel, compression, spring, load, gravity.length());
    let velocity_before_springs = wheel_velocity + point_velocity(other_forces, lever, up) + gravity.dot(up) * dt;
    Some(Constraint {
        rotation_axis: lever.cross(up),
        compliance: 1.0 / (dt * response),
        target_velocity: (spring * held / response).min(push_limit(held, gravity.length())) - velocity_before_springs,
    })
}

fn held_compression(wheel: &SolverWheel, compression: f64, spring: f64, load: f64, gravity: f64) -> f64 {
    if !wheel.auto_level || wheel.ride_height < 0.0 || spring <= 0.0 {
        return compression;
    }

    let sag = load.max(0.0) * gravity / spring;
    compression - wheel.ride_height + sag
}

fn push_limit(compression: f64, gravity: f64) -> f64 {
    let settle = (2.0 * gravity * compression.max(0.0)).sqrt();
    let depth = (compression / SUSPENSION_TRAVEL).clamp(0.0, 1.0);
    settle.max(MAX_SPRING_SPEED * depth.powi(4)).min(MAX_SPRING_SPEED)
}

fn point_velocity(velocity: &BodyVelocity, lever: DVec3, up: DVec3) -> f64 {
    (velocity.linear + velocity.angular.cross(lever)).dot(up)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::suspension::BASE_SPRING_RATE;
    use glam::DMat3;

    const UP: DVec3 = DVec3::Y;
    const GRAVITY: f64 = 9.81;
    const DT: f64 = 0.025;
    const REST_LENGTH: f64 = 1.0;

    struct Vehicle {
        mass: MassData,
        contacts: Vec<DVec3>,
        multipliers: Vec<f64>,
        auto_level: bool,
        height: f64,
        pitch: f64,
        roll: f64,
        velocity: BodyVelocity,
        last_compressions: Vec<f64>,
        lowest_impulse: f64,
        highest_speed: f64,
        roll_torque: f64,
        ride_height: f64,
        reported_inertia: f64,
        ground: f64,
    }

    impl Vehicle {
        fn new(total_mass: f64, inertia: DVec3, multiplier: f64) -> Self {
            let contacts = vec![
                DVec3::new(1.5, 0.0, 3.0),
                DVec3::new(-1.5, 0.0, 3.0),
                DVec3::new(1.5, 0.0, -3.0),
                DVec3::new(-1.5, 0.0, -3.0),
            ];
            Vehicle {
                mass: MassData {
                    total_mass,
                    inverse_mass: 1.0 / total_mass,
                    center_of_mass: DVec3::ZERO,
                    inverse_inertia: DMat3::from_diagonal(inertia.recip()),
                },
                multipliers: vec![multiplier; contacts.len()],
                auto_level: false,
                last_compressions: vec![-1.0; contacts.len()],
                contacts,
                height: REST_LENGTH + 0.5,
                pitch: 0.0,
                roll: 0.0,
                velocity: BodyVelocity { linear: DVec3::ZERO, angular: DVec3::ZERO },
                lowest_impulse: 0.0,
                highest_speed: 0.0,
                roll_torque: 0.0,
                ride_height: -1.0,
                reported_inertia: 1.0,
                ground: 0.0,
            }
        }

        fn compression(&self, contact: DVec3) -> f64 {
            let height = self.height + self.roll * contact.x - self.pitch * contact.z;
            REST_LENGTH - height + self.ground
        }

        fn step(&mut self) {
            let measured: Vec<f64> = self.contacts.iter().map(|&c| self.compression(c)).collect();
            let wheels: Vec<SolverWheel> = self
                .contacts
                .iter()
                .enumerate()
                .map(|(i, &contact)| SolverWheel {
                    contact,
                    multiplier: self.multipliers[i],
                    auto_level: self.auto_level,
                    load_fraction: 1.0 / self.contacts.len() as f64,
                    compression: if i == 0 { measured[0] } else { self.last_compressions[i] },
                    age_in_steps: if i == 0 { 0.0 } else { 1.0 },
                    ride_height: self.ride_height,
                })
                .collect();

            let roll = BodyVelocity { linear: DVec3::ZERO, angular: self.mass.inverse_inertia * DVec3::new(0.0, 0.0, self.roll_torque * DT) };
            let reported = MassData { inverse_inertia: self.mass.inverse_inertia / self.reported_inertia, ..self.mass };
            let impulses = calculate_impulses(&reported, &wheels, &self.velocity, &roll, DVec3::new(0.0, -GRAVITY, 0.0), DT).unwrap();

            for (i, &contact) in self.contacts.iter().enumerate() {
                self.lowest_impulse = self.lowest_impulse.min(impulses[i]);
                let lever = contact - self.mass.center_of_mass;
                self.velocity.linear += UP * impulses[i] * self.mass.inverse_mass;
                self.velocity.angular += self.mass.inverse_inertia * lever.cross(UP * impulses[i]);
            }
            self.velocity.linear.y -= GRAVITY * DT;
            self.velocity.angular += self.mass.inverse_inertia * DVec3::new(0.0, 0.0, self.roll_torque * DT);

            self.height += self.velocity.linear.y * DT;
            self.pitch += self.velocity.angular.x * DT;
            self.roll += self.velocity.angular.z * DT;

            self.last_compressions = measured;
            self.highest_speed = self.highest_speed.max(self.velocity.linear.length()).max(self.velocity.angular.length());
        }

        fn run(&mut self, steps: usize) {
            for _ in 0..steps {
                self.step();
            }
        }

        fn average_compression(&self) -> f64 {
            self.contacts.iter().map(|&c| self.compression(c)).sum::<f64>() / self.contacts.len() as f64
        }
    }

    fn expected_sag(total_mass: f64, multiplier: f64) -> f64 {
        total_mass * GRAVITY / (4.0 * BASE_SPRING_RATE * multiplier)
    }

    #[test]
    fn rests_at_weight_divided_by_spring() {
        let mut vehicle = Vehicle::new(2012.0, DVec3::new(381.0, 894.0, 872.0), 1.0);
        vehicle.run(800);
        let sag = vehicle.average_compression();
        assert!((sag - expected_sag(2012.0, 1.0)).abs() < 0.01, "sag {sag}");
    }

    #[test]
    fn more_weight_sinks_deeper() {
        let mut light = Vehicle::new(2012.0, DVec3::new(381.0, 894.0, 872.0), 1.0);
        let mut heavy = Vehicle::new(4012.0, DVec3::new(1500.0, 2000.0, 2000.0), 1.0);
        light.run(800);
        heavy.run(800);
        assert!(heavy.average_compression() > light.average_compression());
    }

    #[test]
    fn stiff_springs_stay_stable_on_light_corners() {
        let mut vehicle = Vehicle::new(4012.0, DVec3::new(381.0, 894.0, 872.0), 1000.0);
        vehicle.run(800);
        assert!(vehicle.highest_speed < 10.0, "speed {}", vehicle.highest_speed);
        let sag = vehicle.average_compression();
        let rigid_sag = GRAVITY * DT * DT / MAX_STIFFNESS;
        assert!((sag - rigid_sag).abs() < 0.005, "sag {sag}");
    }

    #[test]
    fn tilted_landing_does_not_blow_up() {
        let mut vehicle = Vehicle::new(4012.0, DVec3::new(381.0, 894.0, 872.0), 2.0);
        vehicle.height = REST_LENGTH + 2.0;
        vehicle.pitch = 0.2;
        vehicle.roll = 0.1;
        vehicle.run(1200);
        assert!(vehicle.highest_speed < 20.0, "speed {}", vehicle.highest_speed);
        assert!(vehicle.pitch.abs() < 0.02 && vehicle.roll.abs() < 0.02, "pitch {} roll {}", vehicle.pitch, vehicle.roll);
    }

    #[test]
    fn never_pulls() {
        let mut vehicle = Vehicle::new(4012.0, DVec3::new(381.0, 894.0, 872.0), 2.0);
        vehicle.height = REST_LENGTH + 2.0;
        vehicle.pitch = 0.2;
        vehicle.run(1200);
        assert!(vehicle.lowest_impulse >= 0.0);
    }

    #[test]
    fn extremely_light_corners_stay_stable() {
        let mut vehicle = Vehicle::new(4012.0, DVec3::splat(60.0), 1000.0);
        vehicle.height = REST_LENGTH + 1.0;
        vehicle.pitch = 0.15;
        vehicle.run(1600);
        assert!(vehicle.highest_speed < 20.0, "speed {}", vehicle.highest_speed);
        assert!(vehicle.pitch.abs() < 0.03, "pitch {}", vehicle.pitch);
    }

    #[test]
    fn heavy_end_sits_lower() {
        let mut vehicle = Vehicle::new(2012.0, DVec3::new(381.0, 894.0, 872.0), 1.0);
        vehicle.mass.center_of_mass = DVec3::new(0.0, 0.0, 1.0);
        vehicle.run(1200);
        let front = vehicle.compression(vehicle.contacts[0]);
        let rear = vehicle.compression(vehicle.contacts[2]);
        assert!(front > rear, "front {front} rear {rear}");
    }

    #[test]
    fn adding_weight_to_light_vehicle_never_rises() {
        let mut light = Vehicle::new(200.0, DVec3::new(40.0, 90.0, 90.0), 1.0);
        let mut heavier = Vehicle::new(1600.0, DVec3::new(320.0, 720.0, 720.0), 1.0);
        light.run(800);
        heavier.run(800);
        assert!(heavier.average_compression() >= light.average_compression() - 0.005);
    }

    #[test]
    fn auto_level_sits_at_same_height_for_any_weight() {
        for (mass, inertia) in [(13.0, DVec3::splat(3.0)), (2012.0, DVec3::new(381.0, 894.0, 872.0)), (8000.0, DVec3::splat(4000.0))] {
            let mut vehicle = Vehicle::new(mass, inertia, 1.0);
            vehicle.auto_level = true;
            vehicle.run(1200);
            let sag = vehicle.average_compression();
            assert!((sag - crate::suspension::AUTO_SAG).abs() < 0.01, "mass {mass} sag {sag}");
        }
    }

    #[test]
    fn ride_height_holds_for_any_weight() {
        for ride_height in [0.05, 0.3, 0.6] {
            for mass in [2012.0, 8048.0] {
                let mut vehicle = Vehicle::new(mass, DVec3::new(381.0, 894.0, 872.0) * (mass / 2012.0), 1.0);
                vehicle.auto_level = true;
                vehicle.ride_height = ride_height;
                vehicle.run(1600);
                let sag = vehicle.average_compression();
                assert!((sag - ride_height).abs() < 0.01, "mass {mass} wanted {ride_height} got {sag}");
            }
        }
    }

    #[test]
    fn ride_height_is_ignored_for_fixed_springs() {
        let mut vehicle = Vehicle::new(2012.0, DVec3::new(381.0, 894.0, 872.0), 1.0);
        vehicle.ride_height = 0.05;
        vehicle.run(1200);
        assert!((vehicle.average_compression() - expected_sag(2012.0, 1.0)).abs() < 0.01);
    }

    #[test]
    fn auto_level_trim_makes_it_firmer() {
        let mut vehicle = Vehicle::new(2012.0, DVec3::new(381.0, 894.0, 872.0), 2.0);
        vehicle.auto_level = true;
        vehicle.run(1200);
        let sag = vehicle.average_compression();
        assert!((sag - crate::suspension::AUTO_SAG / 2.0).abs() < 0.01, "sag {sag}");
    }

    #[test]
    fn cornering_lean_matches_spring_rate() {
        let mut vehicle = Vehicle::new(2012.0, DVec3::new(381.0, 894.0, 872.0), 1.0);
        vehicle.auto_level = true;
        vehicle.run(800);
        let spring = crate::suspension::auto_spring_rate(1.0, 2012.0 / 4.0, GRAVITY);
        let expected_roll = 0.05;
        vehicle.roll_torque = expected_roll * spring * 4.0 * 1.5 * 1.5;
        vehicle.run(1600);
        assert!((vehicle.roll / expected_roll - 1.0).abs() < 0.05, "roll {} expected {}", vehicle.roll, expected_roll);
    }

    #[test]
    fn stiff_springs_do_not_launch_off_a_step() {
        let mut vehicle = Vehicle::new(40052.0, DVec3::new(7600.0, 17800.0, 17400.0), 10.0);
        vehicle.auto_level = true;
        vehicle.run(800);
        let settled = vehicle.height;
        vehicle.height -= 1.0;
        let mut highest = vehicle.height;
        let mut fastest_rise: f64 = 0.0;
        for _ in 0..400 {
            vehicle.step();
            highest = highest.max(vehicle.height);
            fastest_rise = fastest_rise.max(vehicle.velocity.linear.y);
        }
        assert!(fastest_rise <= MAX_SPRING_SPEED + 0.5, "rose at {fastest_rise}");
        assert!(highest < settled + 0.75, "flew to {} above rest", highest - settled);
    }

    #[test]
    fn very_stiff_springs_settle_when_the_body_turns_easier_than_reported() {
        let mut vehicle = Vehicle::new(52.0, DVec3::new(60.0, 150.0, 100.0), 40.0);
        vehicle.auto_level = true;
        vehicle.reported_inertia = 2.0;
        vehicle.run(800);
        vehicle.height += 0.05;
        vehicle.velocity.linear.y = -0.5;
        vehicle.run(60);
        let mut fastest: f64 = 0.0;
        for _ in 0..100 {
            vehicle.step();
            fastest = fastest.max(vehicle.velocity.linear.y.abs());
        }
        assert!(fastest < 0.05, "still bouncing at {fastest}");
    }

    #[test]
    fn rigid_springs_do_not_bounce_off_a_sudden_bump() {
        let mut vehicle = Vehicle::new(52.0, DVec3::new(60.0, 150.0, 100.0), 40.0);
        vehicle.auto_level = true;
        vehicle.run(800);
        let settled = vehicle.height;
        vehicle.velocity.linear.y = -0.7;
        vehicle.ground = 0.4;
        let mut highest = f64::MIN;
        for _ in 0..80 {
            vehicle.step();
            highest = highest.max(vehicle.height);
        }
        let overshoot = highest - (settled + 0.4);
        assert!(overshoot < 0.05, "bounced {overshoot} above rest");
    }

    #[test]
    fn airborne_wheels_do_nothing() {
        let vehicle = Vehicle::new(2012.0, DVec3::splat(1000.0), 1.0);
        let wheels = [SolverWheel { contact: DVec3::ZERO, multiplier: 1.0, auto_level: false, load_fraction: 1.0, compression: -0.5, age_in_steps: 0.0, ride_height: -1.0 }];
        let still = BodyVelocity { linear: DVec3::ZERO, angular: DVec3::ZERO };
        let impulses = calculate_impulses(&vehicle.mass, &wheels, &vehicle.velocity, &still, DVec3::new(0.0, -GRAVITY, 0.0), DT).unwrap();
        assert_eq!(impulses, vec![0.0]);
    }
}
