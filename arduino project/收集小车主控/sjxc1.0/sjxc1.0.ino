#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>
#include <Wire.h>
#include <Adafruit_PWMServoDriver.h>
#include <Servo.h>
//定义电机pwm频率 
#define PWM_FREQ 1600 
// 创建PCA9685对象，默认I2C地址为0x40
Adafruit_PWMServoDriver pwm = Adafruit_PWMServoDriver();
// 创建舵机对象
Servo myServo1; Servo myServo2; Servo myServo3; 
//定义舵机控制引脚9右，10左，6
int servoPin_1 = 9;int servoPin_2 = 10;int servoPin_3 = 6;
int angle = 90;  // 当前角度
// 定义电机控制通道
const int MOTOR_A_PWM = 0;  // PCA9685的通道0
const int MOTOR_B_PWM = 1;  // PCA9685的通道1
const int MOTOR_C_PWM = 2;  // PCA9685的通道2
const int MOTOR_D_PWM = 3;  // PCA9685的通道3
// 定义电机控制引脚
const int INA_1= 14;const int INB_1= 15;const int INA_2= 17;const int INB_2= 16;
const int INA_3= 3;const int INB_3= 2;const int INA_4= 5;const int INB_4= 4;
//遥杆数据初始变量
int init_L_up_down,init_R_up_down,init_L_left_right,init_R_left_right;
//定义接收数据结构体
struct Signal {
  byte L_up_down;//上为0，下为255
  byte R_up_down;//上为0，下为255
  byte L_left_right;//左为255，右为0
  byte R_left_right;//左为255，右为0
  byte R_b; // 遥感1开关状态，0为按下
};
//主循环函数计数计时变量
unsigned int count = 0;
//计数变量
unsigned long lastRecvTime = 0;
//RF24设置
Signal data;
const uint64_t pipeIn = 0xE9E8F0F0E2LL;
RF24 radio(7, 8);
//标志位变量
bool newDataReceived = false; // 新增标志位（主要用于调试信息发送）
bool timeoutFlag = false; // 新增超时标志位
bool get_init_value_flag = true; //获得初始化摇杆值标志位
//初始化结构体
void ResetData()
{
    data.L_up_down = 127;
    data.R_up_down = 127;
    data.L_left_right = 127;
    data.R_left_right = 127;
    data.R_b = 1; // 初始化开关状态
}


//------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

//初始化函数
void setup()
{
    Serial.begin(9600); // 初始化串口通信，波特率为9600
    // 初始化PCA9685
    pwm.begin();
    pwm.setPWMFreq(PWM_FREQ);  // 设置PWM频率
    // 初始化舵机连接和设置舵机初始角度
    myServo1.attach(servoPin_1);myServo2.attach(servoPin_2);myServo3.attach(servoPin_3); 
    myServo1.write(angle);myServo2.write(180-angle);myServo3.write(90);
    // 将控制引脚设置为输出模式
    pinMode(INA_1, OUTPUT);pinMode(INB_1, OUTPUT);//左前M1
    pinMode(INA_2, OUTPUT);pinMode(INB_2, OUTPUT);//右前M2
    pinMode(INA_3, OUTPUT);pinMode(INB_3, OUTPUT);//后左M3
    pinMode(INA_4, OUTPUT); pinMode(INB_4, OUTPUT);//后右M4
    // 初始状态：所有电机停止
    digitalWrite(INA_1, HIGH);digitalWrite(INB_1, HIGH);
    digitalWrite(INA_2, HIGH);digitalWrite(INB_2, HIGH);
    digitalWrite(INA_3, HIGH);digitalWrite(INB_3, HIGH);
    digitalWrite(INA_4, HIGH);digitalWrite(INB_4, HIGH);
    setMotorSpeed(MOTOR_A_PWM, INA_1, INB_1, 0);
    setMotorSpeed(MOTOR_B_PWM, INA_2, INB_2, 0);
    setMotorSpeed(MOTOR_C_PWM, INA_3, INB_3, 0);
    setMotorSpeed(MOTOR_D_PWM, INA_4, INB_4, 0);
    //初始化接收模块
    ResetData();
    radio.begin();
    radio.openReadingPipe(1, pipeIn);
    radio.startListening();
}
//主循环函数
void loop()
{
    count++;//循环计数+1
    recvData();
    unsigned long now = millis();
    if (now - lastRecvTime > 250) {
        ResetData();
        timeoutFlag = true; // 超过一秒未收到数据，设置超时标志位
    }
    //超时部分处理
    if (timeoutFlag) {
      setMotorSpeed(MOTOR_A_PWM, INA_1, INB_1, 0);
      setMotorSpeed(MOTOR_B_PWM, INA_2, INB_2, 0);
      setMotorSpeed(MOTOR_C_PWM, INA_3, INB_3, 0);
      setMotorSpeed(MOTOR_D_PWM, INA_4, INB_4, 0);
      timeoutFlag = false; // 处理完超时情况，重置标志位
    }
    //定时处理部分
    if (count == 1000) {
      count = 0;
    }
    //调试信息部分
    if (newDataReceived) {
        // 将接收到的数据发送到串口监视器
        Serial.print("L_up_down: ");
        Serial.print(data.L_up_down);
        Serial.print(", R_up_down: ");
        Serial.print(data.R_up_down);
        Serial.print(", L_left_right: ");
        Serial.print(data.L_left_right); 
        Serial.print(", R_left_right: ");
        Serial.print(data.R_left_right);
        Serial.print(", R_b: ");
        Serial.print(data.R_b);
        Serial.println();
        Serial.print("init:L_up_down: ");
        Serial.print(init_L_up_down);
        Serial.print(", R_up_down: ");
        Serial.print(init_R_up_down);
        Serial.print(", L_left_right: ");
        Serial.print(init_L_left_right); 
        Serial.print(", R_left_right: ");
        Serial.print(init_R_left_right);
        Serial.println();
        Serial.print("speed:L_up_down: ");
        Serial.print(map_value_to_speed(data.L_up_down,init_L_up_down) );
        Serial.print(", R_up_down: ");
        Serial.print(map_value_to_speed(data.R_up_down,init_R_up_down));
        Serial.print(", L_left_right: ");
        Serial.print(map_value_to_speed(data.L_left_right,init_L_left_right)); 
        Serial.print(", R_left_right: ");
        Serial.print(map_value_to_speed(data.R_left_right,init_R_left_right));
        Serial.println();
        newDataReceived = false; // 发送完数据后，重置标志位
    }
} 

//---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
//初始化摇杆零值
void get_init_value()
{
  init_L_up_down=data.L_up_down;
  init_R_up_down=data.R_up_down;
  init_L_left_right=data.L_left_right;
  init_R_left_right=data.R_left_right;
}
//接收数据函数
void recvData()
{
    while (radio.available()) {
        radio.read(&data, sizeof(Signal));
        lastRecvTime = millis();
        newDataReceived = true; // 接收到新数据，设置标志位
        timeoutFlag = false; // 接收到新数据，重置超时标志位
        if(get_init_value_flag)
        {
        get_init_value_flag=false;
        get_init_value();
        }
        do_command();
        kqz_control();
    }
}
//小车马达速度控制函数
void setMotorSpeed(int pwmChannel, int dirPin1, int dirPin2, int speed) 
{
  // 处理刹车状态
  if (speed == 0)
  {
    digitalWrite(dirPin1, HIGH);
    digitalWrite(dirPin2, HIGH);
    pwm.setPWM(pwmChannel, 0, 0);  // 关闭PWM输出
    return;
  }
  // 设置方向
  if (speed > 0) 
  {
    digitalWrite(dirPin1, HIGH);
    digitalWrite(dirPin2, LOW);
  } 
  else 
  {
    digitalWrite(dirPin1, LOW);
    digitalWrite(dirPin2, HIGH);
    speed = -speed;  // 转为正数用于PWM
  }
  // 设置PWM占空比（0-4095）
  pwm.setPWM(pwmChannel, 0, speed);
}
//映射函数，把0~255变为-4095~4095
int map_value_to_speed(int value,int init) 
{
  int b;
  if(value>init)
  {
    b=map(value,init, 255, 0, 2000);
  }
  else
  {
    b=map(value, 0, init, -2000, 0);
  }
  return b;
}
//映射函数，把0~255变为0~120
int map_value_to_servo(int value,int init) 
{
  int b;
  if(value>init)
  {
    b=map(value,init, 255, 60, 120);
  }
  else
  {
    b=map(value, 0, init, 0, 60);
  }
  return b;
}
// 全向运动控制函数
void moveOmni(int vx, int vy, int vz) 
{
  // 根据麦克纳姆轮运动学公式计算各轮速度
  int speed1 = vx - vy - vz;
  int speed2 = vx + vy + vz;
  int speed3 = vx + vy - vz;
  int speed4 = vx - vy + vz;
  // 设置各轮速度
  setMotorSpeed(MOTOR_A_PWM, INA_1, INB_1, speed1);
  setMotorSpeed(MOTOR_B_PWM, INA_2, INB_2, speed2);
  setMotorSpeed(MOTOR_C_PWM, INA_3, INB_3, speed3);
  setMotorSpeed(MOTOR_D_PWM, INA_4, INB_4, speed4);
}
//执行任务函数
void do_command()
{
   int vx,vy,vz;
   vx=-(map_value_to_speed(data.L_up_down,init_L_up_down));
   vy=-(map_value_to_speed(data.L_left_right,init_L_left_right));
   vz=map_value_to_speed(data.R_left_right,init_R_left_right);
   moveOmni(vx,vy,vz);
}
//扣球罩控制函数
void kqz_control()
{
  angle=120-map_value_to_servo(data.R_up_down,init_R_up_down);
  myServo1.write(angle);myServo2.write(180-angle);
  if(data.R_b==0)
  {myServo3.write(125);}
  else
  {myServo3.write(90);}
  Serial.print(angle);
  Serial.println();
}









