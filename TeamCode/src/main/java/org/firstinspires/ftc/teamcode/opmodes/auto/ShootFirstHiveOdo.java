
/*   MIT License
 *   Copyright (c) [2026] [Base 10 Assets, LLC]
 *
 *   Permission is hereby granted, free of charge, to any person obtaining a copy
 *   of this software and associated documentation files (the "Software"), to deal
 *   in the Software without restriction, including without limitation the rights
 *   to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *   copies of the Software, and to permit persons to whom the Software is
 *   furnished to do so, subject to the following conditions:
 *
 *   The above copyright notice and this permission notice shall be included in all
 *   copies or substantial portions of the Software.
 *
 *   THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *   IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *   FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *   AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *   LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *   OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *   SOFTWARE.
 */

package org.firstinspires.ftc.teamcode.opmodes.auto;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.subassemblies.Watchdog;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.LocalizationManager;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.Navigator;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.localizers.PinpointOdo;
import org.firstinspires.ftc.teamcode.util.Path;
import org.firstinspires.ftc.teamcode.util.Pose;

/*
 * This file includes an autonomous (driver-controlled) file for the goBILDA® StarterBot for the
 * 2026-2027 FIRST® Tech Challenge. It leverages a differential/Skid-Steer system for robot mobility,
 * one motor driving an intake roller, two servos which pull elements out of corners, and a high-speed
 * launcher motor.
 *
 * Likely the most niche concept we'll use in this example is closed-loop motor velocity control.
 * This control method reads the current speed as reported by the motor's encoder and applies a varying
 * amount of power to reach, and then hold a target velocity. The FTC SDK calls this control method
 * "RUN_USING_ENCODER". This contrasts to the default "RUN_WITHOUT_ENCODER" where you control the
 * power applied to the motor directly.
 * Since the dynamics of a launcher wheel system varies greatly from those of most other FTC mechanisms,
 * we will also need to adjust the "PIDF" coefficients with some that are a better fit for our application.
 */
@Config
@Autonomous(name = "Shoot first hive (w/ odometry)", group = "StarterBot")
// @Disabled
public class ShootFirstHiveOdo extends OpMode {

    private FtcDashboard dash;

    // Declare OpMode members.
    private DcMotorEx launcher = null;
    private DcMotor intake = null;
    private Servo flowerServo = null;
    private CRServo rightIntakeServo = null;
    private CRServo windmillServo = null;

    // Odometry and navigation
    private PinpointOdo pinpointOdo;
    private Navigator navigator;
    private Watchdog watchdog;

    // Original movement timers retained for reference.
    // Movement is now controlled by odometry waypoints instead.
    public static int firstTimer = 1600;
    public static int secondTimer = 2900;
    public static int thirdTimer = 800;

    // Odometry starting position and movement waypoints.
    public static Pose STARTING_POSE = new Pose(0, 0, 0);
    public static Pose POSE_1 = new Pose(0, -95, 0);
    public static Pose POSE_2 = new Pose(-210, -95, 0);
    public static Pose POSE_3 = new Pose(-210, -125, 0);

    /*
     * These two variables are used to control the velocity of the launcher motor.
     * They are both in encoder ticks per second. The motors we use in the FIRST
     * Tech Challenge
     * have encoders with a resolution of 28 ticks per revolution. We can convert
     * this to RPM
     * by dividing the value by 28, to get to revolutions per second, before
     * multiplying by 60
     * to get revolutions per minute.
     * We pass the target velocity variable to our motor to set the goal. We use the
     * min velocity
     * in the launch() function to only run the windmill servo when the motor is
     * spinning fast
     * enough to make a successful throw.
     */
    public static int LAUNCHER_TARGET_VELOCITY = 1125; // Ticks / second
    public static int LAUNCHER_MIN_VELOCITY = 1050;

    /*
     * These two variables store the power we need to apply to the motors. In other
     * cases, we may
     * choose to declare these variables inside the arcadeDrive() function, instead
     * we declare them
     * here so that we can access them in our main loop for telemetry.
     */

    // Create a variable to set to the intake.
    double intakePower;

    // State machine
    private State state = State.NOT_STARTED;

    private ElapsedTime launchTimer = new ElapsedTime();

    private boolean launching = false;

    private Path path1;

    /*
     * Code to run ONCE when the driver hits INIT
     */
    @Override
    public void init() {

        // INIT
        dash = FtcDashboard.getInstance();

        /*
         * Initialize the hardware variables. Note that the strings used here as
         * parameters
         * to 'get' must correspond to the names assigned during the robot configuration
         * step.
         */

        pinpointOdo = new PinpointOdo(this, STARTING_POSE);

        LocalizationManager localizationManager = new LocalizationManager(this, pinpointOdo);

        navigator = new Navigator(this, localizationManager);
        watchdog = new Watchdog(this);

        intake = hardwareMap.get(DcMotor.class, "intake");
        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        windmillServo = hardwareMap.get(CRServo.class, "windmill");
        flowerServo = hardwareMap.get(Servo.class, "flower_servo");
        rightIntakeServo = hardwareMap.get(CRServo.class, "right_intake_servo");

        /*
         * Here we set our launcher to the RUN_USING_ENCODER runmode.
         * If you notice that you have no control over the velocity of the motor, it
         * just jumps
         * right to a number much higher than your set point, make sure that your
         * encoders are plugged
         * into the port right beside the motor itself. And that the motors polarity is
         * consistent
         * through any wiring.
         */
        launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        launcher.setPIDFCoefficients(
                DcMotor.RunMode.RUN_USING_ENCODER,
                new PIDFCoefficients(40, 0, 0, 12.5));

        /*
         * set Feeders to an initial value to initialize the servo controller
         */
        rightIntakeServo.setPower(0);
        windmillServo.setPower(0);

        /*
         * Much like our drivetrain motors, we set the right intake servo to reverse so
         * that both
         * servos work to pull elements into the intake.
         */
        rightIntakeServo.setDirection(DcMotorSimple.Direction.FORWARD);
        windmillServo.setDirection(DcMotorSimple.Direction.FORWARD);

        intake.setZeroPowerBehavior(BRAKE);

        /*
         * Tell the driver that initialization is complete.
         */
        telemetry.addData("Status", "Initialized");

        // Create the odometry path.
        path1 = new Path(POSE_1, POSE_2, POSE_3);

        navigator.setTargetPose(STARTING_POSE);
    }

    @Override
    public void start() {

        navigator.start();
        navigator.enableMovement();

        state = State.LAUNCHING;
        launchTimer.reset();
    }

    @Override
    public void loop() {

        switch (state) {

            case NOT_STARTED:
                break;

            case LAUNCHING:

                // Start launcher
                if (!launching) {
                    launcher.setVelocity(LAUNCHER_TARGET_VELOCITY);
                    launching = true;
                    launchTimer.reset();
                }

                // Wait for launcher to reach minimum velocity
                if (launcher.getVelocity() > LAUNCHER_MIN_VELOCITY) {

                    windmillServo.setPower(1);

                    intakePower = 0.5;
                    intake.setPower(intakePower);
                    rightIntakeServo.setPower(intakePower);
                }

                telemetry.addData("Flywheel Speed (TPS)", launcher.getVelocity());

                TelemetryPacket packet = new TelemetryPacket();
                packet.put("Flywheel Speed (TPS)", launcher.getVelocity());
                dash.sendTelemetryPacket(packet);

                // 10 seconds reached — shut everything off
                if (launchTimer.seconds() >= 10) {

                    stopLauncher();

                    state = State.MOVING;
                }

                break;

            case MOVING:

                // Follow the odometry path.
                if (!path1.isComplete()) {
                    path1.execute(navigator);
                } else {
                    state = State.DONE;
                }

                break;

            case DONE:

                stopLauncher();
                requestOpModeStop();

                break;
        }

        // Update navigation and watchdog.
        navigator.update();
        watchdog.update();
        navigator.runTelemetry();

        telemetry.addData("State", state);
        telemetry.addData("Navigator isAtTarget", navigator.isAtTarget());
        telemetry.addData("Path is complete", path1.isComplete());
        telemetry.addData("Current position", navigator.getCurrentPose().toString());

        if (navigator.getTargetPose() != null) {
            telemetry.addData("Target position", navigator.getTargetPose().toString());
        } else {
            telemetry.addData("Target position", null);
        }

    }

    /*
     * Stop launcher and intake mechanisms.
     */
    private void stopLauncher() {

        launcher.setVelocity(0);
        windmillServo.setPower(0);

        intakePower = 0;
        intake.setPower(0);
        rightIntakeServo.setPower(0);
    }

    private enum State {
        NOT_STARTED,
        LAUNCHING,
        MOVING,
        DONE
    }
}
