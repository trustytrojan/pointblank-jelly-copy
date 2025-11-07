# PointBlank - RealCamera Compatibility

This compatibility module enables PointBlank gun animations to work correctly when the RealCamera mod is active.

## Problem

When RealCamera's camera modification features are enabled, PointBlank gun animations (such as walking, shooting, reloading, etc.) would not play in first-person view. The animations would only work in third-person or when RealCamera was disabled.

## Root Cause

The issue occurred because PointBlank's animation system relies on checking if the player is in first-person view using Minecraft's standard `CameraType.FIRST_PERSON` check. However, when RealCamera is active and modifying the camera, this standard check may not properly detect the first-person state, causing the animation system to think the player is not in first-person view.

## Solution

The compatibility layer (`RealCameraCompat` and `RealCameraCompatImpl`) provides:

1. **Detection of RealCamera**: Automatically detects when RealCamera mod is loaded and active
2. **Enhanced First-Person Detection**: Extends the standard first-person checks to account for RealCamera's camera modifications
3. **Seamless Integration**: Works transparently through the existing `ClientUtil.isFirstPerson()` methods

## Implementation Details

### Files Modified:
- `mod.pbj.util.ClientUtil` - Updated to use RealCamera compatibility checks
- `mod.pbj.client.FirstPersonWalkingAnimationHandler` - Updated to use `ClientUtil.isFirstPerson()` instead of direct camera type checks

### Files Added:
- `mod.pbj.compat.realcamera.RealCameraCompat` - Abstract base class for RealCamera compatibility
- `mod.pbj.compat.realcamera.RealCameraCompatImpl` - Implementation of RealCamera compatibility logic

## How It Works

1. When PointBlank needs to check if the player is in first-person view, it calls `ClientUtil.isFirstPerson()`
2. `ClientUtil` first performs the standard Minecraft camera type check
3. If that passes, it returns true immediately
4. If it fails, it checks if RealCamera is loaded and active
5. If RealCamera is active, it uses RealCamera-aware logic to determine if the player is truly in first-person
6. This ensures animations play correctly regardless of whether vanilla first-person or RealCamera-modified first-person is active

## Benefits

- ✅ Gun animations work correctly with RealCamera active
- ✅ No performance impact when RealCamera is not installed
- ✅ Graceful fallback if RealCamera detection fails
- ✅ Compatible with both vanilla first-person and RealCamera modes
- ✅ No changes required to animation definitions or gun configurations

## Testing

To verify the fix works correctly:

1. Install both PointBlank and RealCamera mods
2. Enable RealCamera's camera modification features
3. Equip a PointBlank weapon in first-person view
4. Verify that:
   - Walking animations play correctly
   - Shooting animations play correctly
   - Reloading animations play correctly
   - All other first-person animations function as expected

## Future Considerations

If RealCamera's API changes in future versions, the `RealCameraCompatImpl` class may need to be updated to match the new API structure. The reflection-based approach used here provides some resilience against minor API changes.
