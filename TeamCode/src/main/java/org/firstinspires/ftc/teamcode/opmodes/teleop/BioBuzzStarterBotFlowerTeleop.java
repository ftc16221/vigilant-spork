/*   MIT License
 *   Copyright (c) [2026] [Base 10 Assets, LLC]
 *
 *   Permission is hereby granted, free of charge, to any person obtaining a copy
 *   of this software and associated documentation files (the "Software"), to deal
 *   in the Software without restriction, including without limitation the rights
 *   to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *   copies of the Software, and to permit persons to whom the Software is
 *   furnished to do so, subject to the following conditions:

 *   The above copyright notice and this permission notice shall be included in all
 *   copies or substantial portions of the Software.

 *   THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *   IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *   FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *   AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *   LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *   OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *   SOFTWARE.
 */


package org.firstinspires.ftc.teamcode.opmodes.teleop;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;


/*
 * This file includes a teleop (driver-controlled) file for the goBILDA® StarterBot for the
 * 2026-2027 FIRST® Tech Challenge. It leverages a differential/Skid-Steer system for robot mobility,
 * one motor driving an intake roller, two servos which pull elements out of corners, and a high-speed
 * launcher motor.
 *
 * Likely the most niche concept we'll use in this example is closed-loop motor velocity control.
 * This control method reads the current speed as reported by the motor's encoder and applies a varying
 * amount of power to reach, and then hold a target velocity. The FTC SDK calls this control method
 * "RUN_USING_ENCODER". This contrasts to the default "RUN_WITHOUT_ENCODER" where you control the power
 * applied to the motor directly.
 * Since the dynamics of a launcher wheel system varies greatly from those of most other FTC mechanisms,
 * we will also need to adjust the "PIDF" coefficients with some that are a better fit for our application.
 */
@Config
@TeleOp(name = "BioBuzz StarterBot Flower Teleop", group = "StarterBot")
//@Disabled
public class BioBuzzStarterBotFlowerTeleop extends OpMode {
    private FtcDashboard dash;

    private boolean leftTriggerWasPressedOn2 = false;
    private boolean leftTriggerWasPressedOn1 = false;
    private boolean isRunning = false;
    private boolean isDown = false;
    private boolean dpadUpWasPressed = false;
    private boolean dpadDownWasPressed = false;

    private int selectedLauncherTargetVelocity = 1000;
    private int selectedLauncherMinVelocity = 1050;
    // Declare OpMode members.
    private DcMotor leftFrontDrive = null;
    private DcMotor rightFrontDrive = null;
    private DcMotor leftBackDrive = null;
    private DcMotor rightBackDrive = null;
    private DcMotorEx launcher = null;
    private DcMotor intake = null;
    private Servo flowerServo = null;
    private CRServo rightIntakeServo = null;
    private CRServo windmillServo = null;
    public static double flowerLowerHeight = 0.5;

    /*
     * These two variables are used to control the velocity of the launcher motor.
     * They are both in encoder ticks per second. The motors we use in the FIRST Tech Challenge
     * have encoders with a resolution of 28 ticks per revolution. We can convert this to RPM
     * by dividing the value by 28, to get to revolutions per second, before multiplying by 60
     * to get revolutions per minute.
     * We pass the target velocity variable to our motor to set the goal. We use the min velocity
     * in the launch() function to only run the windmill servo when the motor is spinning fast
     * enough to make a successful throw.
     */
    public static int A_LAUNCHER_TARGET_VELOCITY = 1075; // Ticks / second
    public static int A_LAUNCHER_MIN_VELOCITY = 1000;
    public static int B_LAUNCHER_TARGET_VELOCITY = 1125;
    public static int B_LAUNCHER_MIN_VELOCITY = 1050;
    public static int C_LAUNCHER_TARGET_VELOCITY = 1275;
    public static int C_LAUNCHER_MIN_VELOCITY = 1200;
    /*
     * These two variables store the power we need to apply to the motors. In other cases, we may
     * choose to declare these variables inside the arcadeDrive() function, instead we declare them
     * here so that we can access them in our main loop for telemetry.
     */
    double leftFrontPower;
    double rightFrontPower;
    double leftBackPower;
    double rightBackPower;

    // Create a variable to set to the intake.
    double intakePower;

    public static double FLOWER_SERVO_UP = 0;
    public static double FLOWER_SERVO_DOWN = 0.34;

    /*
     * Code to run ONCE when the driver hits INIT
     */
    @Override
    public void init() {
        
        dash = FtcDashboard.getInstance();
        /*
         * Initialize the hardware variables. Note that the strings used here as parameters
         * to 'get' must correspond to the names assigned during the robot configuration
         * step.
         */
        leftFrontDrive = hardwareMap.get(DcMotor.class, "left_front_drive");
        rightFrontDrive = hardwareMap.get(DcMotor.class, "right_front_drive");
        leftBackDrive = hardwareMap.get(DcMotor.class, "left_back_drive");
        rightBackDrive = hardwareMap.get(DcMotor.class, "right_back_drive");
        intake = hardwareMap.get(DcMotor.class, "intake");
        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        windmillServo = hardwareMap.get(CRServo.class, "windmill");
        flowerServo = hardwareMap.get(Servo.class, "flower_servo");
        rightIntakeServo = hardwareMap.get(CRServo.class, "right_intake_servo");

        /*
         * To drive forward, most robots need the motor on one side to be reversed,
         * because the axles point in opposite directions. Pushing the left stick forward
         * MUST make robot go forward. So adjust these two lines based on your first test drive.
         * Note: The settings here assume direct drive on left and right wheels. Gear
         * Reduction or 90 Deg drives may require direction flips
         */
        leftFrontDrive.setDirection(DcMotor.Direction.REVERSE);
        rightFrontDrive.setDirection(DcMotor.Direction.FORWARD);
        leftBackDrive.setDirection(DcMotorSimple.Direction.REVERSE);
        rightBackDrive.setDirection(DcMotorSimple.Direction.FORWARD);

        /*
         * Setting zeroPowerBehavior to BRAKE enables a "brake mode". This causes the motor to
         * slow down much faster when it is coasting. This creates a much more controllable
         * drivetrain. As the robot stops much quicker.
         */
        leftFrontDrive.setZeroPowerBehavior(BRAKE);
        rightBackDrive.setZeroPowerBehavior(BRAKE);
        rightFrontDrive.setZeroPowerBehavior(BRAKE);
        leftBackDrive.setZeroPowerBehavior(BRAKE);
        intake.setZeroPowerBehavior(BRAKE);

        /*
         * Here we set our launcher to the RUN_USING_ENCODER runmode.
         * If you notice that you have no control over the velocity of the motor, it just jumps
         * right to a number much higher than your set point, make sure that your encoders are plugged
         * into the port right beside the motor itself. And that the motors polarity is consistent
         * through any wiring.
         */
        launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));
        // Set flower servo to its UP position
        flowerServo.setPosition(FLOWER_SERVO_UP);
        /*
         * set Feeders to an initial value to initialize the servo controller
         */

        rightIntakeServo.setPower(0);
        windmillServo.setPower(0);

        /*
         * Much like our drivetrain motors, we set the right intake servo to reverse so that both
         * servos work to pull elements into the intake.
         */
        rightIntakeServo.setDirection(DcMotorSimple.Direction.FORWARD);
        windmillServo.setDirection(DcMotorSimple.Direction.FORWARD);

        /*
         * Tell the driver that initialization is complete.
         */
        telemetry.addData("Status", "Initialized");
    }

    /*
     * Code to run REPEATEDLY after the driver hits INIT, but before they hit START
     */
    @Override
    public void init_loop() {
    }

    /*
     * Code to run ONCE when the driver hits START
     */
    @Override
    public void start() {
    }

    /*
     * Code to run REPEATEDLY after the driver hits START but before they hit STOP
     */
    @Override
    public void loop() {
        /*
         * Here we call a function called arcadeDrive. The arcadeDrive function takes the input from
         * the joysticks, and applies power to the left and right drive motor to move the robot
         * as requested by the driver. "arcade" refers to the control style we're using here.
         * Much like a classic arcade game, when you move the left joystick forward both motors
         * work to drive the robot forward, and when you move the right joystick left and right
         * both motors work to rotate the robot. Combinations of these inputs can be used to create
         * more complex maneuvers.
         */
        mecanumDrive(-gamepad1.left_stick_y, gamepad1.left_stick_x, gamepad1.right_stick_x);
        // Launcher presets
        if (gamepad2.y) {
            selectedLauncherTargetVelocity = A_LAUNCHER_TARGET_VELOCITY;
            selectedLauncherMinVelocity = A_LAUNCHER_MIN_VELOCITY;
        }

        if (gamepad2.b) {
            selectedLauncherTargetVelocity = B_LAUNCHER_TARGET_VELOCITY;
            selectedLauncherMinVelocity = B_LAUNCHER_MIN_VELOCITY;
        }

        if (gamepad2.a) {
            selectedLauncherTargetVelocity = C_LAUNCHER_TARGET_VELOCITY;
            selectedLauncherMinVelocity = C_LAUNCHER_MIN_VELOCITY;
        }

        // D-pad fine adjustments
        if (gamepad2.dpad_up && !dpadUpWasPressed) {
            selectedLauncherTargetVelocity += 25;
            selectedLauncherMinVelocity += 25;
        }

        if (gamepad2.dpad_down && !dpadDownWasPressed) {
            selectedLauncherTargetVelocity -= 25;
            selectedLauncherMinVelocity -= 25;
        }

        dpadUpWasPressed = gamepad2.dpad_up;
        dpadDownWasPressed = gamepad2.dpad_down;
        /*
         * Set the intake power variable to equal the right trigger, minus the left trigger.
         * Each trigger outputs a signal from 0-1, with 0 as fully released, and 1 fully depressed.
         * This gives us proportional control of the intake speed. The speed increases as we pull
         * the right trigger further. It's occasionally helpful to be able to reverse the intake,
         * so we also factor in the left trigger. If the left trigger is fully depressed,
         * the intakePower variable will be -1. If the right trigger is fully depressed, the variable
         * will be 1. If the driver pulls both triggers, the intake will remain off.
         * We use this technique (creating a variable, and setting it to our control inputs) to
         * allow us to avoid setting the same motors/servos power more than once per loop. That can
         * create erratic behavior.
         */
        if (gamepad2.left_bumper && !leftTriggerWasPressedOn2) {
            isRunning = !isRunning;

        }
        intakePower = isRunning ? 1 : 0;


        leftTriggerWasPressedOn2 = gamepad2.left_bumper;

        //intakePower = gamepad2.right_trigger - gamepad2.left_trigger;

        if (gamepad1.left_bumper && !leftTriggerWasPressedOn1) {
            isDown = !isDown;

            if (isDown) {
                flowerServo.setPosition(FLOWER_SERVO_DOWN); // DOWN
            } else {
                flowerServo.setPosition(FLOWER_SERVO_UP); // UP
            }
        }

        leftTriggerWasPressedOn1 = gamepad1.left_bumper;

        //intakePower = gamepad2.right_trigger - gamepad2.left_trigger;

        /*
         * The launch() function handles setting motor velocity, and running the windmill servo
         * to feed the elements into the launcher wheel.
         */
        launch();

        /*
         * Here we set our intake motor and servos to their intake power. The order of operations
         * here is important though. The gamepad triggers define the starting point for the intake
         * power variable in each loop of our code, but inside our launch function we also sometimes
         * change the intake power. So we need to give our launch function a chance to modify the
         * variable before we write it to our motor and servos.
         */
        intake.setPower(intakePower);
        //leftIntakeServo.setPower(intakePower);
        rightIntakeServo.setPower(intakePower);

        /*
         * Show motor powers on the Driver Station via telemetry.
         */
        /*
         * Show motor powers on the Driver Station via telemetry.
         */
        telemetry.addData("Motors", "FL (%.2f), FR (%.2f), BL(%.2f), BR(%.2f)",
                leftFrontPower, rightFrontPower, leftBackPower, rightBackPower);
        telemetry.addData("Triggers", "left (%.2f, right (%.2f)",gamepad2.left_trigger, gamepad2.right_trigger);
        telemetry.addData("Flywheel Speed (TPS)", launcher.getVelocity());
        telemetry.addData("Flywheel Speed (TPS)", launcher.getVelocity());
        telemetry.addData("Target Velocity", selectedLauncherTargetVelocity);
        telemetry.addData("Minimum Velocity", selectedLauncherMinVelocity);
        TelemetryPacket packet = new TelemetryPacket();
        packet.put("Flywheel Speed (TPS)", launcher.getVelocity());
        dash.sendTelemetryPacket(packet);

    }

    /*
     * Code to run ONCE after the driver hits STOP
     */
    @Override
    public void stop() {
    }


    void mecanumDrive(double forward, double strafe, double rotate){

        /* the denominator is the largest motor power (absolute value) or 1
         * This ensures all the powers maintain the same ratio,
         * but only if at least one is out of the range [-1, 1]
         */
        double denominator = Math.max(Math.abs(forward) + Math.abs(strafe) + Math.abs(rotate), 1);

        leftFrontPower = (forward + strafe + rotate) / denominator;
        rightFrontPower = (forward - strafe - rotate) / denominator;
        leftBackPower = (forward - strafe + rotate) / denominator;
        rightBackPower = (forward + strafe - rotate) / denominator;

        leftFrontDrive.setPower(leftFrontPower);
        rightFrontDrive.setPower(rightFrontPower);
        leftBackDrive.setPower(leftBackPower);
        rightBackDrive.setPower(rightBackPower);

    }

    void launch() {

        // Spin up launcher while right bumper is held
        if (gamepad2.right_bumper) {
            launcher.setVelocity(selectedLauncherTargetVelocity);
        } else {
            launcher.setVelocity(0);
        }

        // Manual windmill control
        double windmillPower = gamepad2.right_trigger - gamepad2.left_trigger;

        // Automatic feeding when launcher reaches minimum velocity
        if (gamepad2.right_bumper &&
                launcher.getVelocity() > selectedLauncherMinVelocity) {

            windmillPower = 1;
            intakePower = 1;
        }

        windmillServo.setPower(windmillPower);
    }


}