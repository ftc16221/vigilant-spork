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
    public BiobuzzLimelightCam(OpMode opMode) {
        super(opMode);
    }

    public List<LLResultTypes.FiducialResult> getFilteredTags(Global.Alliance alliance) {
        LLResult result = this.getResult();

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