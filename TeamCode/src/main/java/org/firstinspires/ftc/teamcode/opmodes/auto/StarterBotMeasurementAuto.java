
package org.firstinspires.ftc.teamcode.opmodes.auto;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.subassemblies.autonomous.localizers.LimelightCam;

import java.util.ArrayList;
import java.util.List;

@Config
@Autonomous(name = "StarterBot Measurement Auto", group = "StarterBot")
public class StarterBotMeasurementAuto extends OpMode {

    public static int LAUNCHER_TARGET_VELOCITY = 1275;
    public static int LAUNCHER_MIN_VELOCITY = 1225;

    private DcMotorEx launcher = null;
    private CRServo windmillServo = null;

    public static boolean IS_BLUE = false;

    private CRServo rightIntakeServo = null;

    private DcMotor intake = null;

    private LimelightCam limelight;

    MultipleTelemetry telemetryA = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

    private State state = State.NOT_STARTED;

    boolean launching = false;

    double intakePower;

    ElapsedTime timer = new ElapsedTime();

    @Override
    public void init() {
        limelight = new LimelightCam(this);

        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        windmillServo = hardwareMap.get(CRServo.class, "windmill");
//        rightIntakeServo = hardwareMap.get(CRServo.class, "right_intake_servo");
        intake = hardwareMap.get(DcMotor.class, "intake");

        launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));
        windmillServo.setPower(0);
        windmillServo.setDirection(DcMotorSimple.Direction.FORWARD);

        telemetryA.addData("Status", "Initialized");
    }

    @Override
    public void start() {
        timer.reset();
    }

    @Override
    public void loop() {

        limelight.update();

        switch (state) {
            case NOT_STARTED:
                state = State.LAUNCHING;
                break;

            case LAUNCHING:
                if (!launching) {
                    launcher.setVelocity(LAUNCHER_TARGET_VELOCITY);
                    launching = true;
                }

                if (launcher.getVelocity() > LAUNCHER_MIN_VELOCITY) {
                    windmillServo.setPower(1);

                    intakePower = 0.5;
                    intake.setPower(intakePower);
                    rightIntakeServo.setPower(intakePower);
                }

                if (timer.seconds() > 5) {
                    launcher.setVelocity(0);
                    windmillServo.setPower(0);

                    intakePower = 0;
                    intake.setPower(0);
                    rightIntakeServo.setPower(0);

                    state = State.READING_TAGS;
                }

                break;

            case READING_TAGS:
                break;
        }

        LLResult result = limelight.getResult();
        List<LLResultTypes.FiducialResult> filteredTags = getFilteredTags(result);

        telemetryA.addData("state", state);
        telemetryA.addData("Flywheel Speed (TPS)", launcher.getVelocity());
        telemetryA.addData("Target Velocity", LAUNCHER_TARGET_VELOCITY);
        telemetryA.addData("Minimum Velocity", LAUNCHER_MIN_VELOCITY);

        telemetryA.addData("isValid", result.isValid());

        if (result.isValid()) {
            telemetryA.addData("tx", result.getTx());
            telemetryA.addData("ty", result.getTy());
            telemetryA.addData("ta", result.getTa());
            telemetryA.addData("botPose", result.getBotpose());
            telemetryA.addData("botPoseAvgArea", result.getBotposeAvgArea());
            telemetryA.addData("botPoseAvgDist", result.getBotposeAvgDist());
        }

        telemetryA.addData("All Detected Tag IDs", limelight.getDetectedTagIds().toString());

        List<Integer> filteredTagIds = new ArrayList<>();

        for (LLResultTypes.FiducialResult tag : filteredTags) {
            filteredTagIds.add(tag.getFiducialId());
        }

        telemetryA.addData("Filtered Tag IDs", filteredTagIds.toString());

        telemetryA.addData("Group 1/2 Selected",
                filteredTags.isEmpty() ? "None" :
                        IS_BLUE
                                ? (filteredTags.get(0).getFiducialId() <= 41 ? "38-41" : "42-45")
                                : (filteredTags.get(0).getFiducialId() <= 33 ? "30-33" : "34-37")
        );

        if (!filteredTags.isEmpty()) {
            telemetryA.addData(
                    "Target Tag Pose Relative to Robot",
                    filteredTags.get(0).getTargetPoseCameraSpace()
            );
        }

        telemetryA.update();
    }

    private List<LLResultTypes.FiducialResult> getFilteredTags(LLResult result) {
        List<LLResultTypes.FiducialResult> group1 = new ArrayList<>();
        List<LLResultTypes.FiducialResult> group2 = new ArrayList<>();

        for (LLResultTypes.FiducialResult tag : result.getFiducialResults()) {
            int id = tag.getFiducialId();

            if (IS_BLUE) {
                if (id >= 38 && id <= 41) group1.add(tag);
                if (id >= 42 && id <= 45) group2.add(tag);
            } else {
                if (id >= 30 && id <= 33) group1.add(tag);
                if (id >= 34 && id <= 37) group2.add(tag);
            }
        }

        return group1.size() >= group2.size() ? group1 : group2;
    }

    @Override
    public void stop() {
        launcher.setVelocity(0);
        windmillServo.setPower(0);

        intake.setPower(0);
//        rightIntakeServo.setPower(0);
    }

    private enum State {
        NOT_STARTED, LAUNCHING, READING_TAGS
    }
}
