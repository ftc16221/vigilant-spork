//package org.firstinspires.ftc.teamcode.opmodes.tests;
//
//import com.qualcomm.robotcore.eventloop.opmode.Disabled;
//import com.qualcomm.robotcore.eventloop.opmode.OpMode;
//import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//import com.qualcomm.robotcore.hardware.DcMotor;
//import com.qualcomm.robotcore.hardware.TouchSensor;
//
//import org.firstinspires.ftc.teamcode.util.Global;
//
//@Disabled
//@TeleOp(group = Global.OpModeGroup.DO_NOT_BREAK)
//public class MotorTouchTestOpMode extends OpMode {
//
//    DcMotor motor;
//    TouchSensor touchSensor;
//
//    @Override
//    public void init() {
//        motor = hardwareMap.get(DcMotor.class, "motor");
//        touchSensor = hardwareMap.get(TouchSensor.class, "touchSensor");
//
//        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
//
//        telemetry.addData("Status", "Initialized");
//        telemetry.update();
//    }
//
//    @Override
//    public void loop() {
//        if (touchSensor.isPressed()) {
//            motor.setPower(0.5);
//            telemetry.addData("Touch Sensor", "Pressed (Running)");
//        } else {
//            motor.setPower(0.0);
//            telemetry.addData("Touch Sensor", "Released (Stopped)");
//        }
//
//        telemetry.addData("Motor Power", motor.getPower());
//        telemetry.addData("Motor Position", motor.getCurrentPosition());
//        telemetry.update();
//    }
//}