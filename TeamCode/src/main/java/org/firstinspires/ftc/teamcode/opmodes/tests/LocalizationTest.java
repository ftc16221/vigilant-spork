package org.firstinspires.ftc.teamcode.opmodes.tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.Utility;

import org.firstinspires.ftc.teamcode.subassemblies.MecDriveBase;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.LocalizationManager;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.Navigator;
import org.firstinspires.ftc.teamcode.subassemblies.autonomous.localizers.PinpointOdo;
import org.firstinspires.ftc.teamcode.util.Drawing;
import org.firstinspires.ftc.teamcode.util.Global;
import org.firstinspires.ftc.teamcode.util.Pose;

@Utility(name = "Test Localization System", description = "Tests the localization of the robot; useful for debugging autonomous")
public class LocalizationTest extends LinearOpMode{

    public void runOpMode() {

        MecDriveBase driveBase = new MecDriveBase(this);
        LocalizationManager localizationManager = new LocalizationManager(this,
                new PinpointOdo(this, Global.lastPose)
        );
        Navigator navigator = new Navigator(this, localizationManager);
        Drawing drawing = new Drawing(navigator);
        navigator.disableMovement();

        waitForStart();

        if (opModeIsActive()) {
            navigator.start();
            while (opModeIsActive()) {
                driveBase.control(gamepad1);
                navigator.update();
                drawing.prep();
                drawing.update();

                Pose currentPose = navigator.getCurrentPose();
                if (currentPose == null) {
                    telemetry.addLine("currentPose is null");
                } else {
                    telemetry.addData("x", currentPose.x);
                    telemetry.addData("y", currentPose.y);
                    telemetry.addData("h", currentPose.h);
                }
                telemetry.update();
                drawing.send();
            }
        }
    }
}
