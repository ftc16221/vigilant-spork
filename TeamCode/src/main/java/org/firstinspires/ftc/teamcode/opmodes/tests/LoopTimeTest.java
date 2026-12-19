package org.firstinspires.ftc.teamcode.opmodes.tests;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;
import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.teamcode.subassemblies.Indicator;
import org.firstinspires.ftc.teamcode.subassemblies.MecDriveBase;
import org.firstinspires.ftc.teamcode.subassemblies.Watchdog;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.LocalizationManager;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.Navigator;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.localizers.LimelightCam;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.localizers.PinpointOdo;
import org.firstinspires.ftc.teamcode.util.Drawing;
import org.firstinspires.ftc.teamcode.util.Global;

@Utility(name = "Test Looptimes",
        description = "Tests the time it takes for each loop to run, broken down by each subassembly.\nLooptimes should be >20 ms," +
                "if they are greater than that the driver controls begin to have noticeable latency and PIDs perform worse")
public class LoopTimeTest extends OpMode {

    MecDriveBase driveBase;
    Indicator indicator;
    Navigator navigator;
    LimelightCam limelightCam;
    Drawing drawing;
    Watchdog watchdog;

    double lastTime = 0;

    @Override public void init() {
        driveBase = new MecDriveBase(this);
        limelightCam = new LimelightCam(this);
        LocalizationManager localizationManager = new LocalizationManager(
                this,
                new PinpointOdo(this, Global.lastPose),
                limelightCam
        );
        navigator = new Navigator(this, localizationManager);
        indicator = new Indicator(this);
        drawing = new Drawing(navigator);
        watchdog = new Watchdog(this);

        driveBase.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
    }

    @Override public void loop() {
        double runtime = getRuntime();
        telemetry.addData("Total", runtime);
        telemetry.addData("OpMode Processes", "%.3f", timeSinceLastCall());
        driveBase.control(gamepad1);
        telemetry.addData("DriveBase", "%.3f", timeSinceLastCall());
        navigator.update();
        telemetry.addData("Spindexer", "%.3f", timeSinceLastCall());
        watchdog.update();
        telemetry.addData("Watchdog", "%.3f", timeSinceLastCall());
        indicator.update();
        telemetry.addData("Indicator", "%.3f", timeSinceLastCall());
    }

    double timeSinceLastCall() {
        double currentTime = System.nanoTime();
        double dt = currentTime - lastTime;
        lastTime = currentTime;
        return dt / 1e6;
    }
}
