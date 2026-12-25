package cm.naxa.tv

import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import org.webrtc.*

/** A short-lived, send-only guest. No external discovery server or credentials in the APK. */
class AndroidStagePeer(context:Context):StagePeer {
 private val app=context.applicationContext
 private var factory:PeerConnectionFactory?=null
 private var peer:PeerConnection?=null
 private var audio:AudioSource?=null
 private var mic:AudioTrack?=null
 private var video:VideoSource?=null
 private var camera:CameraVideoCapturer?=null
 private var track:VideoTrack?=null
 private var texture:SurfaceTextureHelper?=null
 private var egl:EglBase?=null
 private val gathered=CompletableDeferred<Unit>()
 @Volatile private var failed=false
 override fun healthy()=!failed
 private val observer=object:PeerConnection.Observer {
  override fun onSignalingChange(value:PeerConnection.SignalingState){}
  override fun onIceConnectionChange(value:PeerConnection.IceConnectionState){
   if(value==PeerConnection.IceConnectionState.FAILED||value==PeerConnection.IceConnectionState.DISCONNECTED)failed=true
  }
  override fun onIceConnectionReceivingChange(value:Boolean){}
  override fun onIceGatheringChange(value:PeerConnection.IceGatheringState){
   if(value==PeerConnection.IceGatheringState.COMPLETE)gathered.complete(Unit)
  }
  override fun onIceCandidate(candidate:IceCandidate){}
  override fun onIceCandidatesRemoved(candidates:Array<out IceCandidate>){}
  override fun onAddStream(stream:MediaStream){}
  override fun onRemoveStream(stream:MediaStream){}
  override fun onDataChannel(channel:DataChannel){channel.close()}
  override fun onRenegotiationNeeded(){}
  override fun onAddTrack(receiver:RtpReceiver,streams:Array<out MediaStream>){receiver.track()?.setEnabled(false)}
 }
 private class Description:SdpObserver {
  val created=CompletableDeferred<SessionDescription>()
  val applied=CompletableDeferred<Unit>()
  override fun onCreateSuccess(value:SessionDescription){created.complete(value)}
  override fun onCreateFailure(reason:String){created.completeExceptionally(IllegalStateException())}
  override fun onSetSuccess(){applied.complete(Unit)}
  override fun onSetFailure(reason:String){applied.completeExceptionally(IllegalStateException())}
 }
 companion object {
  @Volatile private var ready=false
  @Synchronized private fun initFactory(app:Context){
   if(!ready){
    PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(app).createInitializationOptions())
    ready=true
   }
  }
 }
 override suspend fun offer(withVideo:Boolean):String=withTimeout(15000){
  initFactory(app)
  val f=PeerConnectionFactory.builder().createPeerConnectionFactory().also{factory=it}
  val config=PeerConnection.RTCConfiguration(emptyList()).apply {sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN}
  val pc=checkNotNull(f.createPeerConnection(config,observer)).also{peer=it}
  val source=f.createAudioSource(MediaConstraints()).also{audio=it}
  val a=f.createAudioTrack("guest-audio",source).also{mic=it}
  check(a.setEnabled(false))
  checkNotNull(pc.addTrack(a,listOf("guest")))
  if(withVideo){
   val cameras=Camera2Enumerator(app)
   val front=cameras.deviceNames.first{cameras.isFrontFacing(it)}
   val capturer=checkNotNull(cameras.createCapturer(front,object:CameraVideoCapturer.CameraEventsHandler{
    override fun onCameraError(errorDescription:String){failed=true}
    override fun onCameraDisconnected(){failed=true}
    override fun onCameraFreezed(errorDescription:String){failed=true}
    override fun onCameraOpening(cameraName:String){}
    override fun onFirstFrameAvailable(){}
    override fun onCameraClosed(){}
   })).also{camera=it}
   val display=EglBase.create().also{egl=it}
   val helper=checkNotNull(SurfaceTextureHelper.create("TV-Guest",display.eglBaseContext)).also{texture=it}
   val vs=f.createVideoSource(false).also{video=it}
   capturer.initialize(helper,app,vs.capturerObserver)
   val v=f.createVideoTrack("guest-video",vs).also{track=it}
   check(v.setEnabled(false))
   checkNotNull(pc.addTrack(v,listOf("guest")))
  }
  pc.transceivers.forEach{check(it.setDirection(RtpTransceiver.RtpTransceiverDirection.SEND_ONLY))}
  val create=Description()
  pc.createOffer(create,MediaConstraints())
  val local=Description()
  pc.setLocalDescription(local,create.created.await())
  local.applied.await()
  gathered.await()
  check(healthy())
  pc.localDescription.description
 }
 override suspend fun answer(sdp:String)=withTimeout(10000){
  val remote=Description()
  checkNotNull(peer).setRemoteDescription(remote,SessionDescription(SessionDescription.Type.ANSWER,sdp))
  remote.applied.await()
 }
 override fun transmit(){
  check(healthy())
  camera?.startCapture(640,480,20)
  track?.let{check(it.setEnabled(true))}
  check(checkNotNull(mic).setEnabled(true))
 }
 override fun stop(){
  runCatching{mic?.setEnabled(false)}
  runCatching{track?.setEnabled(false)}
  runCatching{peer?.close()}
  runCatching{camera?.stopCapture()}
  runCatching{camera?.dispose()}
  runCatching{peer?.dispose()}
  runCatching{track?.dispose()}
  runCatching{mic?.dispose()}
  runCatching{video?.dispose()}
  runCatching{audio?.dispose()}
  runCatching{texture?.dispose()}
  runCatching{egl?.release()}
  runCatching{factory?.dispose()}
  mic=null;track=null;peer=null;camera=null;video=null;audio=null;factory=null;texture=null;egl=null
 }
}
