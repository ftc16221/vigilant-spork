package org.firstinspires.ftc.teamcode.subassemblies.autonomous.localizers;

import static java.lang.Double.NaN;
import org.firstinspires.ftc.teamcode.util.Global;
import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.teamcode.util.CircularPoseArray;
import org.firstinspires.ftc.teamcode.util.Localizer;
import org.firstinspires.ftc.teamcode.util.Pose;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagLibrary;
import org.firstinspires.ftc.vision.apriltag.AprilTagMetadata;

import java.util.ArrayList;
import java.util.List;

@Config
public class BiobuzzLimelightCam extends LimelightCam {

    public static int POSE_ARRAY_SIZE = 15; // how many poses that should be stored and averaged
    public static int APRILTAG_PIPELINE_ID = 0;
    public static double LINEAR_TOLERANCE = 5; // cm
    public static double ANGULAR_TOLERANCE = 5;

    private final Limelight3A limelight3A;
    private final AprilTagLibrary tagLibrary;
    private final CircularPoseArray poseArray;

    private LLResult result;

    public boolean useMT2 = true;



    public BiobuzzLimelightCam(OpMode opMode) {
        super(opMode);
    }

    public List<LLResultTypes.FiducialResult> getFilteredTags(Global.Alliance alliance) {
        LLResult result = limelight3A.getLatestResult();

        List<LLResultTypes.FiducialResult> group1 = new ArrayList<>();
        List<LLResultTypes.FiducialResult> group2 = new ArrayList<>();

        for (LLResultTypes.FiducialResult tag : result.getFiducialResults()) {
            int id = tag.getFiducialId();

            if (alliance == Global.Alliance.BLUE) {
                if (id >= 38 && id <= 41) group1.add(tag);
                if (id >= 42 && id <= 45) group2.add(tag);
            } else {
                if (id >= 30 && id <= 33) group1.add(tag);
                if (id >= 34 && id <= 37) group2.add(tag);
            }
        }

        return group1.size() >= group2.size() ? group1 : group2;
    }
    

}